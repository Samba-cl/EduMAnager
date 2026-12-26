package com.edumanage.service;

import com.edumanage.config.AppConfig;
import com.edumanage.config.Database;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.PosixFilePermission;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;
import java.util.logging.Logger;
import java.util.zip.GZIPOutputStream;

/** Sauvegarde SQL compressée de la base MySQL via mysqldump. */
public final class DatabaseBackupService {
    private static final Logger LOGGER = Logger.getLogger(DatabaseBackupService.class.getName());
    private static final String LOCK_NAME = "edumanager_database_backup";
    private static final DateTimeFormatter FILE_TIME = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    public record Settings(Path directory, String mysqldump, LocalDateTime backupAfter, int retentionDays) {}

    public Settings settings() {
        String configuredDirectory = setting("EDU_BACKUP_DIR", "backup.directory",
                Path.of(System.getProperty("user.home"), "EduManager", "backups").toString());
        String configuredClient = setting("EDU_MYSQLDUMP_PATH", "backup.mysqldump.path", "");
        String configuredTime = setting("EDU_BACKUP_TIME", "backup.time", "02:00");
        String configuredRetention = setting("EDU_BACKUP_RETENTION_DAYS", "backup.retention-days", "30");
        int retention;
        try {
            retention = Math.max(1, Integer.parseInt(configuredRetention));
        } catch (NumberFormatException ex) {
            retention = 30;
        }
        return new Settings(Path.of(configuredDirectory).toAbsolutePath().normalize(),
                configuredClient.isBlank() ? findMysqlDump() : configuredClient,
                LocalDate.now().atTime(parseTime(configuredTime)), retention);
    }

    /** Crée au plus une sauvegarde par jour, avec un verrou MySQL partagé entre instances. */
    public Path backupToday() throws SQLException, IOException, InterruptedException {
        Settings settings = settings();
        if (settings.mysqldump().isBlank()) {
            throw new IOException("mysqldump est introuvable. Installez le client MySQL ou configurez EDU_MYSQLDUMP_PATH.");
        }
        Files.createDirectories(settings.directory());
        try (Connection lockConnection = Database.getConnection()) {
            if (!acquireLock(lockConnection)) return null;
            try {
                String dayPrefix = "edumanage-" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE) + "-";
                try (DirectoryStream<Path> files = Files.newDirectoryStream(settings.directory(), dayPrefix + "*.sql.gz")) {
                    if (files.iterator().hasNext()) return null;
                }
                Path result = createDump(settings);
                purgeExpired(settings);
                return result;
            } finally {
                releaseLock(lockConnection);
            }
        }
    }

    private Path createDump(Settings settings) throws SQLException, IOException, InterruptedException {
        DatabaseTarget target = databaseTarget();
        Path credentials = Files.createTempFile(settings.directory(), ".mysql-client-", ".cnf");
        Path stderr = Files.createTempFile(settings.directory(), ".mysql-client-", ".err");
        Path partial = settings.directory().resolve(".edumanage-" + LocalDateTime.now().format(FILE_TIME) + ".sql.gz.part");
        Path completed = settings.directory().resolve("edumanage-" + LocalDateTime.now().format(FILE_TIME) + ".sql.gz");
        try {
            Files.createFile(partial);
            restrictFile(partial);
            String password = target.password() == null ? "" : target.password();
            Files.writeString(credentials,
                    "[client]\nprotocol=tcp\nhost=\"" + escapeOption(target.host()) + "\"\n"
                            + "port=" + target.port() + "\nuser=\"" + escapeOption(target.user()) + "\"\n"
                            + "password=\"" + escapeOption(password) + "\"\n",
                    StandardCharsets.UTF_8);
            restrictFile(credentials);

            ProcessBuilder builder = new ProcessBuilder(settings.mysqldump(),
                    "--defaults-extra-file=" + credentials,
                    "--single-transaction", "--routines", "--triggers", "--events", "--hex-blob",
                    "--default-character-set=utf8mb4", "--databases", target.database());
            builder.redirectError(stderr.toFile());
            Process process = builder.start();
            try (InputStream output = process.getInputStream();
                 OutputStream compressed = new GZIPOutputStream(Files.newOutputStream(partial,
                         StandardOpenOption.WRITE, StandardOpenOption.TRUNCATE_EXISTING))) {
                output.transferTo(compressed);
            } catch (IOException ex) {
                process.destroyForcibly();
                throw ex;
            }

            int exitCode = process.waitFor();
            if (exitCode != 0 || !Files.exists(partial) || Files.size(partial) == 0) {
                String detail = Files.readString(stderr, StandardCharsets.UTF_8).trim();
                Files.deleteIfExists(partial);
                throw new IOException("mysqldump a échoué (code " + exitCode + ")"
                        + (detail.isBlank() ? "." : " : " + detail));
            }
            try {
                Files.move(partial, completed, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(partial, completed, StandardCopyOption.REPLACE_EXISTING);
            }
            restrictFile(completed);
            LOGGER.info("Sauvegarde EduManager créée : " + completed);
            return completed;
        } finally {
            Files.deleteIfExists(credentials);
            Files.deleteIfExists(stderr);
            Files.deleteIfExists(partial);
        }
    }

    private DatabaseTarget databaseTarget() throws IOException {
        boolean webMode = Boolean.parseBoolean(AppConfig.get("edumanager.web-mode", "false"));
        String url = webMode ? requiredEnvironment("EDU_DB_URL") : AppConfig.get("db.url");
        String user = optionalEnvironment("EDU_BACKUP_DB_USER");
        String password = optionalEnvironment("EDU_BACKUP_DB_PASSWORD");
        if (user == null) user = webMode ? requiredEnvironment("EDU_DB_USER") : AppConfig.get("db.user");
        if (password == null) password = webMode ? requiredEnvironment("EDU_DB_PASSWORD") : AppConfig.get("db.password", "");
        try {
            URI uri = URI.create(url.substring("jdbc:".length()));
            String database = uri.getPath() == null ? "" : uri.getPath().replaceFirst("^/", "");
            if (database.isBlank() || uri.getHost() == null) throw new IllegalArgumentException("URL MySQL incomplète.");
            return new DatabaseTarget(uri.getHost(), uri.getPort() < 0 ? 3306 : uri.getPort(), database, user, password);
        } catch (RuntimeException ex) {
            throw new IOException("Impossible de lire l'adresse de la base MySQL pour la sauvegarde.", ex);
        }
    }

    private void purgeExpired(Settings settings) throws IOException {
        LocalDateTime threshold = LocalDateTime.now().minusDays(settings.retentionDays());
        try (DirectoryStream<Path> files = Files.newDirectoryStream(settings.directory(), "edumanage-*.sql.gz")) {
            for (Path file : files) {
                if (Files.getLastModifiedTime(file).toInstant().isBefore(threshold.atZone(java.time.ZoneId.systemDefault()).toInstant())) {
                    Files.deleteIfExists(file);
                }
            }
        }
    }

    private static boolean acquireLock(Connection connection) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("SELECT GET_LOCK(?, 0)")) {
            statement.setString(1, LOCK_NAME);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() && result.getInt(1) == 1;
            }
        }
    }

    private static void releaseLock(Connection connection) {
        try (PreparedStatement statement = connection.prepareStatement("SELECT RELEASE_LOCK(?)")) {
            statement.setString(1, LOCK_NAME);
            statement.executeQuery().close();
        } catch (SQLException ex) {
            LOGGER.warning("Impossible de libérer le verrou de sauvegarde : " + ex.getMessage());
        }
    }

    private static void restrictFile(Path file) {
        try {
            Set<PosixFilePermission> permissions = EnumSet.of(PosixFilePermission.OWNER_READ,
                    PosixFilePermission.OWNER_WRITE);
            Files.setPosixFilePermissions(file, permissions);
        } catch (IOException | UnsupportedOperationException ignored) {
            // Windows applique les droits hérités du dossier de sauvegarde.
        }
    }

    private static String findMysqlDump() {
        String executable = System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win")
                ? "mysqldump.exe" : "mysqldump";
        String pathValue = System.getenv("PATH");
        if (pathValue != null) {
            for (String entry : pathValue.split(java.util.regex.Pattern.quote(java.io.File.pathSeparator))) {
                Path candidate = Path.of(entry, executable);
                if (Files.isRegularFile(candidate)) return candidate.toAbsolutePath().toString();
            }
        }
        if (executable.endsWith(".exe")) {
            for (String candidate : new String[]{"C:\\xampp\\mysql\\bin\\mysqldump.exe",
                    "C:\\Program Files\\MySQL\\MySQL Server 8.0\\bin\\mysqldump.exe"}) {
                if (Files.isRegularFile(Path.of(candidate))) return candidate;
            }
        }
        return "";
    }

    private static String requiredEnvironment(String name) throws IOException {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) throw new IOException("Variable d'environnement absente : " + name);
        return value.trim();
    }

    private static String optionalEnvironment(String name) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? null : value;
    }

    private static String setting(String env, String property, String fallback) {
        String value = System.getenv(env);
        return value == null || value.isBlank() ? AppConfig.get(property, fallback) : value.trim();
    }

    private static java.time.LocalTime parseTime(String value) {
        try {
            return java.time.LocalTime.parse(value);
        } catch (RuntimeException ex) {
            return java.time.LocalTime.of(2, 0);
        }
    }

    private static String escapeOption(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("\r", "").replace("\n", "");
    }

    private record DatabaseTarget(String host, int port, String database, String user, String password) {}
}

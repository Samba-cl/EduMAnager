package com.edumanage.service;

import com.edumanage.config.AppConfig;

import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Déclenche une sauvegarde quotidienne lorsque l'application/API est en fonctionnement. */
public final class DatabaseBackupScheduler {
    private static final Logger LOGGER = Logger.getLogger(DatabaseBackupScheduler.class.getName());
    private static final DatabaseBackupService BACKUPS = new DatabaseBackupService();
    private static ScheduledExecutorService executor;
    private static LocalDate lastCompletedDate;
    private static LocalDateTime retryAfter;

    private DatabaseBackupScheduler() {}

    public static synchronized void start() {
        if (executor != null) return;
        if (!Boolean.parseBoolean(setting("EDU_BACKUP_ENABLED", "backup.enabled", "true"))) {
            LOGGER.info("Sauvegardes automatiques désactivées par configuration.");
            return;
        }
        executor = Executors.newSingleThreadScheduledExecutor(task -> {
            Thread thread = new Thread(task, "edumanager-database-backup");
            thread.setDaemon(true);
            return thread;
        });
        executor.scheduleAtFixedRate(DatabaseBackupScheduler::runIfDue, 10, 60, TimeUnit.SECONDS);
    }

    public static synchronized void stop() {
        if (executor != null) {
            executor.shutdownNow();
            executor = null;
        }
    }

    private static void runIfDue() {
        LocalDateTime now = LocalDateTime.now();
        try {
            DatabaseBackupService.Settings settings = BACKUPS.settings();
            if (now.toLocalTime().isBefore(settings.backupAfter().toLocalTime())) return;
            if (now.toLocalDate().equals(lastCompletedDate)) return;
            if (retryAfter != null && now.isBefore(retryAfter)) return;

            Path result = BACKUPS.backupToday();
            if (result != null || backupExistsToday(settings.directory(), now.toLocalDate())) {
                lastCompletedDate = now.toLocalDate();
                retryAfter = null;
                if (result == null) LOGGER.info("Une sauvegarde quotidienne EduManager existe déjà.");
            } else {
                retryAfter = now.plusMinutes(15);
            }
        } catch (Exception ex) {
            retryAfter = now.plusHours(1);
            LOGGER.log(Level.SEVERE, "Échec de la sauvegarde automatique EduManager. Nouvelle tentative dans une heure.", ex);
        }
    }

    private static boolean backupExistsToday(Path directory, LocalDate date) throws java.io.IOException {
        if (!Files.isDirectory(directory)) return false;
        String prefix = "edumanage-" + date.format(java.time.format.DateTimeFormatter.BASIC_ISO_DATE) + "-";
        try (DirectoryStream<Path> files = Files.newDirectoryStream(directory, prefix + "*.sql.gz")) {
            return files.iterator().hasNext();
        }
    }

    private static String setting(String env, String property, String fallback) {
        String value = System.getenv(env);
        return value == null || value.isBlank() ? AppConfig.get(property, fallback) : value.trim();
    }
}

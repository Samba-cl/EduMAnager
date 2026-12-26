package com.edumanage.service;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Locale;
import java.util.Properties;
import java.util.Set;

/** Client HTTP de l'API UnitechPay pour les checkouts hébergés. */
public final class UnitechPayService {
    private UnitechPayService() {}

    public static final String PROVIDER = "UNITECHPAY";
    public static final long MONTANT_MINIMUM = 100;
    public static final long MONTANT_MAXIMUM = 5_000_000;

    private static final String BASE_URL = "https://api.unitech.sn/api";
    private static final String CHECKOUT_BASE_URL = "https://pay.unitech.sn/checkout/";
    private static final String DEFAULT_RETURN_URL = "https://pay.unitech.sn/";
    private static final String CONFIG_FILE = "unitechpay.properties";
    private static final Set<String> ETATS_PAYES = Set.of("completed", "complete", "paid", "success");
    private static final Set<String> ETATS_NON_PAYES =
            Set.of("failed", "expired", "cancelled", "canceled", "payment_failed", "payment_expired");

    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(15))
            .build();

    private static Properties fileConfig;

    public record DemandePaiement(String checkoutId, String lienPaiement) {}

    public enum Etat { EN_ATTENTE, PAYE, ANNULE }

    public record StatutPaiement(Etat etat, String moyenPaiement, String reponseBrute) {}

    public static boolean estConfigure() {
        return lookup("UNITECHPAY_API_KEY") != null;
    }

    public static boolean estModeTest() {
        String key = lookup("UNITECHPAY_API_KEY");
        return key != null && key.startsWith("sk_test_");
    }

    /** Secret HMAC du webhook ; UnitechPay utilise la clé de l'application ayant créé le checkout. */
    public static String cleWebhook() {
        return required("UNITECHPAY_API_KEY");
    }

    /**
     * Crée un checkout hébergé et retourne son identifiant et son URL.
     */
    public static DemandePaiement demanderPaiement(
            String referenceCommande,
            long montant,
            String description,
            String nomClient,
            String emailClient,
            String telephoneClient
    ) throws IOException, InterruptedException {
        if (montant < MONTANT_MINIMUM || montant > MONTANT_MAXIMUM) {
            throw new IllegalArgumentException(
                    "UnitechPay accepte les montants de " + MONTANT_MINIMUM + " à "
                            + MONTANT_MAXIMUM + " FCFA.");
        }

        JsonObject body = new JsonObject();
        body.addProperty("amount", montant);
        body.addProperty("success_url", optional("UNITECHPAY_SUCCESS_URL", DEFAULT_RETURN_URL));
        body.addProperty("cancel_url", optional("UNITECHPAY_CANCEL_URL",
                optional("UNITECHPAY_SUCCESS_URL", DEFAULT_RETURN_URL)));
        body.addProperty("order_reference", referenceCommande);
        body.addProperty("description", limiter(description, 160));
        body.addProperty("country", "SN");
        ajouterSiRenseigne(body, "customer_name", nomClient);
        ajouterSiRenseigne(body, "customer_email", emailClient);
        ajouterSiRenseigne(body, "customer_phone", telephoneClient);

        HttpRequest request = request(BASE_URL + "?action=create_checkout")
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body.toString(), StandardCharsets.UTF_8))
                .build();
        JsonObject json = envoyer(request);
        verifierSucces(json, "UnitechPay a refusé la création du paiement");

        JsonObject data = objet(json, "data");
        String checkoutId = texte(data, "checkout_id");
        String checkoutUrl = texte(data, "checkout_url");
        if (checkoutId == null || checkoutUrl == null) {
            throw new IOException("Réponse UnitechPay incomplète : checkout_id ou checkout_url absent.");
        }
        return new DemandePaiement(checkoutId, checkoutUrl);
    }

    /** Vérifie le statut du checkout sans se fier à la redirection du navigateur. */
    public static StatutPaiement verifierStatut(String checkoutId)
            throws IOException, InterruptedException {
        String url = BASE_URL + "?action=checkout&checkout_id="
                + URLEncoder.encode(checkoutId, StandardCharsets.UTF_8);
        JsonObject json = envoyer(request(url).GET().build());
        verifierSucces(json, "UnitechPay n'a pas pu vérifier le paiement");

        JsonObject data = objet(json, "data");
        String rawStatus = texte(data, "status");
        if (rawStatus == null) rawStatus = texteRecursif(data, "status");
        if (rawStatus == null) rawStatus = texteRecursif(data, "payment_status");
        if (rawStatus == null) rawStatus = texteRecursif(data, "checkout_status");

        if (rawStatus == null) {
            String transactionReference = texteRecursif(data, "transaction_reference");
            if (transactionReference != null) {
                String transactionUrl = BASE_URL + "?action=transaction&reference="
                        + URLEncoder.encode(transactionReference, StandardCharsets.UTF_8);
                json = envoyer(request(transactionUrl).GET().build());
                verifierSucces(json, "UnitechPay n'a pas pu vérifier la transaction");
                data = objet(json, "data");
                rawStatus = texte(data, "status");
                if (rawStatus == null) rawStatus = texteRecursif(data, "status");
                if (rawStatus == null) rawStatus = texteRecursif(data, "payment_status");
            }
        }

        if (rawStatus == null) {
            throw new IOException("Réponse UnitechPay sans statut de checkout. Champs reçus : "
                    + String.join(", ", data.keySet()) + ".");
        }

        String normalized = rawStatus.toLowerCase(Locale.ROOT).trim();
        Etat state = ETATS_PAYES.contains(normalized)
                ? Etat.PAYE
                : ETATS_NON_PAYES.contains(normalized) ? Etat.ANNULE : Etat.EN_ATTENTE;

        String method = texte(data, "method");
        if (method == null) method = texte(data, "payment_method");
        if (method == null) method = texteRecursif(data, "method");
        if (method == null) method = texteRecursif(data, "payment_method");
        return new StatutPaiement(state, method, json.toString());
    }

    public static String lienDepuisCheckoutId(String checkoutId) {
        return CHECKOUT_BASE_URL + checkoutId;
    }

    private static HttpRequest.Builder request(String url) {
        return HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(30))
                .header("Accept", "application/json")
                .header("Authorization", "Bearer " + required("UNITECHPAY_API_KEY"));
    }

    private static JsonObject envoyer(HttpRequest request)
            throws IOException, InterruptedException {
        HttpResponse<String> response =
                HTTP.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        String body = response.body() == null ? "" : response.body().trim();

        JsonElement element;
        try {
            element = JsonParser.parseString(body);
        } catch (RuntimeException e) {
            throw new IOException("Réponse UnitechPay illisible (HTTP " + response.statusCode() + ").", e);
        }
        if (!element.isJsonObject()) {
            throw new IOException("Réponse UnitechPay inattendue (HTTP " + response.statusCode() + ").");
        }

        JsonObject json = element.getAsJsonObject();
        if (response.statusCode() >= 400) {
            String message = texte(json, "message");
            throw new IOException("UnitechPay a répondu HTTP " + response.statusCode()
                    + (message == null ? "." : " : " + message));
        }
        return json;
    }

    private static void verifierSucces(JsonObject json, String prefix) throws IOException {
        JsonElement success = json.get("success");
        if (success == null || !success.isJsonPrimitive()
                || !success.getAsJsonPrimitive().getAsBoolean()) {
            String message = texte(json, "message");
            throw new IOException(prefix + (message == null ? "." : " : " + message));
        }
    }

    private static JsonObject objet(JsonObject json, String key) throws IOException {
        JsonElement value = json.get(key);
        if (value == null || !value.isJsonObject()) {
            throw new IOException("Réponse UnitechPay inattendue : objet « " + key + " » absent.");
        }
        return value.getAsJsonObject();
    }

    private static String texte(JsonObject json, String key) {
        JsonElement value = json.get(key);
        return value == null || value.isJsonNull() || !value.isJsonPrimitive()
                ? null : value.getAsString();
    }

    private static String texteRecursif(JsonElement element, String key) {
        if (element == null || element.isJsonNull()) return null;
        if (element.isJsonObject()) {
            JsonObject object = element.getAsJsonObject();
            String value = texte(object, key);
            if (value != null) return value;
            for (JsonElement child : object.asMap().values()) {
                value = texteRecursif(child, key);
                if (value != null) return value;
            }
        } else if (element.isJsonArray()) {
            for (JsonElement child : element.getAsJsonArray()) {
                String value = texteRecursif(child, key);
                if (value != null) return value;
            }
        }
        return null;
    }

    private static void ajouterSiRenseigne(JsonObject json, String key, String value) {
        if (value != null && !value.isBlank()) json.addProperty(key, value.trim());
    }

    private static String limiter(String value, int maxLength) {
        if (value == null) return "";
        String trimmed = value.trim();
        return trimmed.length() <= maxLength ? trimmed : trimmed.substring(0, maxLength);
    }

    private static String required(String key) {
        String value = lookup(key);
        if (value == null) {
            throw new IllegalStateException("Configuration manquante : " + key
                    + " (variable d'environnement ou fichier " + CONFIG_FILE + ").");
        }
        return value;
    }

    private static String optional(String key, String fallback) {
        String value = lookup(key);
        return value == null ? fallback : value;
    }

    private static String lookup(String key) {
        String value = System.getenv(key);
        if (value == null || value.isBlank()) value = loadFileConfig().getProperty(key);
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static synchronized Properties loadFileConfig() {
        if (fileConfig != null) return fileConfig;
        Properties properties = new Properties();
        Path path = Path.of(CONFIG_FILE);
        if (Files.isRegularFile(path)) {
            try (InputStream input = Files.newInputStream(path);
                 Reader reader = new InputStreamReader(input, StandardCharsets.UTF_8)) {
                properties.load(reader);
            } catch (IOException e) {
                throw new IllegalStateException(
                        "Impossible de lire " + path.toAbsolutePath() + ".", e);
            }
        }
        fileConfig = properties;
        return fileConfig;
    }
}

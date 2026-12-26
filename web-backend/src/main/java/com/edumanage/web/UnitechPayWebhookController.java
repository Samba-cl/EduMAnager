package com.edumanage.web;

import com.edumanage.dao.PaymentTransactionDAO;
import com.edumanage.service.UnitechPayCandidatureService;
import com.edumanage.service.UnitechPayService;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.GeneralSecurityException;
import java.sql.SQLException;
import java.util.HexFormat;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Endpoint public de réception des événements de paiement signés par UnitechPay. */
@RestController
@RequestMapping("/api/webhooks/unitechpay")
public class UnitechPayWebhookController {
    private final PaymentTransactionDAO transactions = new PaymentTransactionDAO();

    @PostMapping
    public ResponseEntity<?> receive(
            @RequestBody String rawBody,
            @RequestHeader(value = "X-UnitechPay-Signature", required = false) String headerSignature)
            throws SQLException, InterruptedException, IOException, GeneralSecurityException {
        JsonObject payload;
        try {
            JsonElement parsed = JsonParser.parseString(rawBody);
            if (!parsed.isJsonObject()) return ResponseEntity.badRequest().body("JSON objet attendu.");
            payload = parsed.getAsJsonObject();
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body("JSON invalide.");
        }

        if (!signatureValide(rawBody, payload, headerSignature)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Signature UnitechPay invalide.");
        }

        String event = value(payload, "event");
        if (event == null || !(event.startsWith("payment_") || event.equals("payment_updated"))) {
            return ResponseEntity.ok().body("Événement ignoré.");
        }

        // Les versions de payload UnitechPay exposent checkout_id ou reference.
        String checkoutId = value(payload, "checkout_id");
        if (checkoutId == null) checkoutId = value(payload, "reference");
        if (checkoutId == null || checkoutId.isBlank()) {
            return ResponseEntity.badRequest().body("Référence de checkout absente.");
        }
        Integer studentId = transactions.findStudentIdByReference(checkoutId);
        if (studentId == null) {
            // Acquitte les événements étrangers à EduManager pour éviter des relances sans fin.
            return ResponseEntity.ok().body("Checkout inconnu, aucun changement appliqué.");
        }

        // Le webhook sert de signal. Le statut est relu depuis l'API UnitechPay avant toute écriture.
        UnitechPayCandidatureService.ResultatVerification result =
                new UnitechPayCandidatureService().verifier(studentId, null);
        if (!result.problemes().isEmpty()) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body("Confirmation UnitechPay temporairement indisponible.");
        }
        return ResponseEntity.ok().body("Notification traitée.");
    }

    private static boolean signatureValide(String rawBody, JsonObject payload, String headerSignature)
            throws GeneralSecurityException {
        String key = UnitechPayService.cleWebhook();
        if (headerSignature != null && !headerSignature.isBlank()) {
            return constantTimeEquals(hmac(rawBody, key), headerSignature.trim());
        }

        // Fallback documenté par UnitechPay pour les environnements qui retirent les headers.
        String event = value(payload, "event");
        String reference = value(payload, "reference");
        String amount = value(payload, "amount");
        String status = value(payload, "status");
        String signedAt = value(payload, "signed_at");
        String signature = value(payload, "signature");
        if (event == null || reference == null || amount == null || status == null
                || signedAt == null || signature == null) return false;
        String canonical = String.join("|", event, reference, amount, status, signedAt);
        return constantTimeEquals(hmac(canonical, key), signature.trim());
    }

    private static String hmac(String content, String key) throws GeneralSecurityException {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return HexFormat.of().formatHex(mac.doFinal(content.getBytes(StandardCharsets.UTF_8)));
    }

    private static boolean constantTimeEquals(String expected, String received) {
        return MessageDigest.isEqual(expected.getBytes(StandardCharsets.US_ASCII),
                received.getBytes(StandardCharsets.US_ASCII));
    }

    private static String value(JsonObject object, String key) {
        JsonElement element = object.get(key);
        return element == null || element.isJsonNull() || !element.isJsonPrimitive()
                ? null : element.getAsString();
    }
}

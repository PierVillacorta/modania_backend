package cl.modania.modania_api.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import cl.modania.modania_api.dto.OrderResponse;
import cl.modania.modania_api.exception.BadRequestException;

@Service
public class MercadoPagoService {

    private static final Logger log = LoggerFactory.getLogger(MercadoPagoService.class);
    private static final String API_URL = "https://api.mercadopago.com";
    private static final ParameterizedTypeReference<Map<String, Object>> MAP_TYPE =
            new ParameterizedTypeReference<>() { };

    private final RestClient client;
    private final String accessToken;
    private final String frontendUrl;
    private final String notificationUrl;
    private final boolean testMode;
    private final String testBuyerEmail;

    public MercadoPagoService(@Value("${app.mercadopago.access-token:}") String accessToken,
                              @Value("${app.mercadopago.notification-url:}") String notificationUrl,
                              @Value("${app.frontend-url:http://localhost:5173}") String frontendUrl,
                              @Value("${app.mercadopago.test-mode:false}") boolean testMode,
                              @Value("${app.mercadopago.test-buyer-email:}") String testBuyerEmail) {
        this.accessToken = accessToken == null ? "" : accessToken.trim();
        this.notificationUrl = notificationUrl == null ? "" : notificationUrl.trim();
        this.frontendUrl = normalizeBaseUrl(frontendUrl);
        this.testMode = testMode;
        this.testBuyerEmail = testBuyerEmail == null ? "" : testBuyerEmail.trim();
        this.client = RestClient.builder().baseUrl(API_URL).build();
    }

    public record Preference(String id, String initPoint) { }

    public record PaymentInfo(String id, String status, String externalReference, BigDecimal amount) { }

    public Preference createPreference(OrderResponse order) {
        requireToken();

        List<Map<String, Object>> items = new ArrayList<>();
        for (OrderResponse.Item item : order.items()) {
            Map<String, Object> line = new LinkedHashMap<>();
            line.put("title", item.productName());
            line.put("quantity", item.quantity());
            line.put("currency_id", "CLP");
            line.put("unit_price", item.unitPrice().setScale(0, RoundingMode.HALF_UP));
            items.add(line);
        }

        String resultUrl = buildResultUrl();
        String payerEmail = (testMode && !testBuyerEmail.isBlank())
                ? testBuyerEmail
                : order.customerEmail();

        Map<String, Object> payer = new LinkedHashMap<>();
        if (order.customerName() != null && !order.customerName().isBlank()) {
            payer.put("name", order.customerName().trim());
        }
        if (payerEmail != null && !payerEmail.isBlank()) {
            payer.put("email", payerEmail.trim());
        }

        Map<String, Object> backUrls = new LinkedHashMap<>();
        backUrls.put("success", resultUrl);
        backUrls.put("failure", resultUrl);
        backUrls.put("pending", resultUrl);

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("items", items);
        body.put("external_reference", String.valueOf(order.orderId()));
        if (!payer.isEmpty()) {
            body.put("payer", payer);
        }
        body.put("back_urls", backUrls);

        if (resultUrl.startsWith("https://")) {
            body.put("auto_return", "approved");
        }

        if (!notificationUrl.isBlank() && isValidHttpUrl(notificationUrl)) {
            body.put("notification_url", notificationUrl);
        }

        Map<String, Object> response = call(() -> client.post()
                .uri("/checkout/preferences")
                .header("Authorization", "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(MAP_TYPE));

        String id = text(response.get("id"));
        String initPoint = text(response.get("init_point"));

        if (id == null || initPoint == null) {
            throw new BadRequestException("Mercado Pago no devolvió la URL de pago");
        }
        return new Preference(id, initPoint);
    }

    public PaymentInfo getPayment(String paymentId) {
        requireToken();
        if (paymentId == null || !paymentId.matches("\\d{1,20}")) {
            throw new BadRequestException("El identificador de pago no es válido");
        }

        Map<String, Object> response = call(() -> client.get()
                .uri("/v1/payments/{id}", paymentId)
                .header("Authorization", "Bearer " + accessToken)
                .retrieve()
                .body(MAP_TYPE));

        Object amount = response.get("transaction_amount");
        return new PaymentInfo(
                text(response.get("id")),
                text(response.get("status")),
                text(response.get("external_reference")),
                amount == null ? null : new BigDecimal(amount.toString()));
    }

    private String buildResultUrl() {
        String candidate = frontendUrl + "/payment-result";
        if (isValidHttpUrl(candidate)) {
            return candidate;
        }
        throw new BadRequestException("La URL del frontend configurada para back_urls no es válida: " + candidate);
    }

    private static String normalizeBaseUrl(String raw) {
        if (raw == null || raw.isBlank()) {
            return "http://localhost:5173";
        }
        String cleaned = raw.trim();
        while (cleaned.endsWith("/")) {
            cleaned = cleaned.substring(0, cleaned.length() - 1);
        }
        return cleaned;
    }

    private static boolean isValidHttpUrl(String value) {
        try {
            URI uri = URI.create(value.trim());
            String scheme = uri.getScheme();
            return uri.getHost() != null
                    && ("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme));
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    private void requireToken() {
        if (accessToken.isBlank()) {
            throw new BadRequestException("Mercado Pago no está configurado (falta MP_ACCESS_TOKEN)");
        }
    }

    private static Map<String, Object> call(Supplier<Map<String, Object>> request) {
        try {
            Map<String, Object> response = request.get();
            if (response == null) {
                throw new BadRequestException("Mercado Pago no respondió");
            }
            return response;
        } catch (RestClientResponseException ex) {
            log.error("Error Mercado Pago [{}]: {}", ex.getStatusCode(), ex.getResponseBodyAsString());
            throw new BadRequestException("Mercado Pago rechazó la solicitud (" + ex.getStatusCode().value() + ")");
        } catch (RestClientException ex) {
            log.error("Error de red comunicando con Mercado Pago", ex);
            throw new BadRequestException("No se pudo comunicar con Mercado Pago");
        }
    }

    private static String text(Object value) {
        return value == null ? null : value.toString();
    }
}

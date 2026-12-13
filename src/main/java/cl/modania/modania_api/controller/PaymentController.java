package cl.modania.modania_api.controller;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.fasterxml.jackson.annotation.JsonProperty;

import cl.modania.modania_api.dto.OrderResponse;
import cl.modania.modania_api.service.MercadoPagoService;
import cl.modania.modania_api.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

@RestController
@RequestMapping("/api/v1/payments/mercadopago")
@Tag(name = "Pagos", description = "Pago con Mercado Pago Chile (Checkout Pro)")
public class PaymentController {

    public record PreferenceRequest(
            @JsonProperty("order_id") @NotNull(message = "La orden es obligatoria") Long orderId) { }

    public record PreferenceResponse(
            @JsonProperty("preference_id") String preferenceId,
            @JsonProperty("init_point") String initPoint) { }

    public record ConfirmRequest(
            @JsonProperty("order_id") @NotNull(message = "La orden es obligatoria") Long orderId,
            @JsonProperty("payment_id")
            @NotNull(message = "El pago es obligatorio")
            @Pattern(regexp = "\\d{1,20}", message = "El identificador de pago no es válido") String paymentId) { }

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/preference")
    @Operation(summary = "Crea la preferencia de pago y devuelve la URL de Mercado Pago (init_point)",
               description = "La orden debe estar PENDING o FAILED. Redirige al cliente a init_point para pagar.")
    @ApiResponse(responseCode = "200", description = "Preferencia creada")
    @ApiResponse(responseCode = "400", description = "Orden no pagable o Mercado Pago no configurado")
    public PreferenceResponse createPreference(@Valid @RequestBody PreferenceRequest request) {
        MercadoPagoService.Preference preference = paymentService.createPreference(request.orderId());
        return new PreferenceResponse(preference.id(), preference.initPoint());
    }

    @PostMapping("/confirm")
    @Operation(summary = "Confirma un pago al volver de Mercado Pago",
               description = "Verifica el payment_id contra la API de Mercado Pago. approved -> PAID (descuenta stock); "
                       + "rejected/cancelled -> FAILED; pending -> la orden sigue PENDING.")
    public OrderResponse confirm(@Valid @RequestBody ConfirmRequest request) {
        return paymentService.confirm(request.orderId(), request.paymentId());
    }

    @PostMapping("/webhook")
    @Operation(summary = "Aviso (webhook) de Mercado Pago",
               description = "Mercado Pago llama aquí cuando cambia un pago. Siempre responde 200.")
    public ResponseEntity<Void> webhook(@RequestParam Map<String, String> params,
                                        @RequestBody(required = false) Map<String, Object> body) {
        String type = params.getOrDefault("type", params.get("topic"));
        String id = params.getOrDefault("data.id", params.get("id"));
        if (id == null && body != null && body.get("data") instanceof Map<?, ?> data && data.get("id") != null) {
            id = data.get("id").toString();
            if (type == null && body.get("type") != null) {
                type = body.get("type").toString();
            }
        }
        if ("payment".equals(type) && id != null) {
            try {
                paymentService.handleWebhook(id);
            } catch (RuntimeException ignored) {
                // Se responde 200 igual: la back_url /confirm también resuelve el pago
            }
        }
        return ResponseEntity.ok().build();
    }
}

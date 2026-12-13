package cl.modania.modania_api.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Set;

import org.springframework.stereotype.Service;

import cl.modania.modania_api.dto.OrderResponse;
import cl.modania.modania_api.exception.BadRequestException;

/**
 * Orquesta el pago con Mercado Pago: crea la preferencia y, cuando el pago termina,
 * lo verifica contra la API de Mercado Pago antes de marcar la orden como PAID o FAILED.
 */
@Service
public class PaymentService {

    private static final Set<String> FAILED_STATUSES = Set.of("rejected", "cancelled", "refunded", "charged_back");

    private final MercadoPagoService mercadoPago;
    private final OrderService orderService;

    public PaymentService(MercadoPagoService mercadoPago, OrderService orderService) {
        this.mercadoPago = mercadoPago;
        this.orderService = orderService;
    }

    public MercadoPagoService.Preference createPreference(Long orderId) {
        OrderResponse order = orderService.findForPayment(orderId);
        // FAILED también se puede pagar de nuevo ("Volver a intentar")
        if (!"PENDING".equals(order.status()) && !"FAILED".equals(order.status())) {
            throw new BadRequestException("La orden #" + orderId + " ya no admite pago (estado " + order.status() + ")");
        }
        return mercadoPago.createPreference(order);
    }

    /** Verifica el pago en Mercado Pago y actualiza la orden. Es idempotente (el webhook y la back_url pueden repetirse). */
    public OrderResponse confirm(Long orderId, String paymentId) {
        OrderResponse order = orderService.findForPayment(orderId);
        MercadoPagoService.PaymentInfo payment = mercadoPago.getPayment(paymentId);

        if (!String.valueOf(orderId).equals(payment.externalReference())) {
            throw new BadRequestException("El pago no corresponde a esta orden");
        }
        if ("PAID".equals(order.status()) || "CANCELLED".equals(order.status())) {
            return order; // ya resuelta: nunca se degrada una orden pagada
        }

        String status = payment.status() == null ? "" : payment.status();
        if ("approved".equals(status)) {
            BigDecimal expectedClp = order.items().stream()
                    .map(i -> i.unitPrice().setScale(0, RoundingMode.HALF_UP)
                            .multiply(BigDecimal.valueOf(i.quantity())))
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            boolean matchesExact = payment.amount() != null && payment.amount().compareTo(order.total()) == 0;
            boolean matchesClp = payment.amount() != null && payment.amount().compareTo(expectedClp) == 0;

            if (!matchesExact && !matchesClp) {
                throw new BadRequestException("El monto pagado no coincide con el total de la orden");
            }
            return orderService.updateStatus(orderId, "PAID"); // descuenta el stock
        }
        if (FAILED_STATUSES.contains(status)) {
            return orderService.updateStatus(orderId, "FAILED");
        }
        return order; // pending / in_process / authorized: sigue PENDING hasta el aviso final
    }

    /** Aviso (webhook) de Mercado Pago: trae el id del pago; la orden se obtiene de su external_reference. */
    public void handleWebhook(String paymentId) {
        MercadoPagoService.PaymentInfo payment = mercadoPago.getPayment(paymentId);
        if (payment.externalReference() != null && payment.externalReference().matches("\\d{1,18}")) {
            confirm(Long.valueOf(payment.externalReference()), paymentId);
        }
    }
}
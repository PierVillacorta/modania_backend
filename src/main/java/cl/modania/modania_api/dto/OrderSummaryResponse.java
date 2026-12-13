package cl.modania.modania_api.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonProperty;

import cl.modania.modania_api.entity.Order;

public record OrderSummaryResponse(
        @JsonProperty("order_id") Long id,
        String status,
        BigDecimal total,
        @JsonProperty("created_at") LocalDateTime createdAt,
        @JsonProperty("customer_name") String customerName,
        @JsonProperty("customer_email") String customerEmail,
        String address,
        String region,
        String commune,
        @JsonProperty("payment_method") String paymentMethod
) {
    public static OrderSummaryResponse from(Order order) {
        return new OrderSummaryResponse(
                order.getId(),
                order.getStatus(),
                order.getTotal(),
                order.getCreatedAt(),
                order.getCustomerName(),
                order.getCustomerEmail(),
                order.getDeliveryAddress(),
                order.getDeliveryRegion(),
                order.getDeliveryCommune(),
                order.getPaymentMethod()
        );
    }
}
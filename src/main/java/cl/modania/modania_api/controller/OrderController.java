package cl.modania.modania_api.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import cl.modania.modania_api.dto.CreateOrderRequest;
import cl.modania.modania_api.dto.OrderResponse;
import cl.modania.modania_api.dto.OrderSummaryResponse;
import cl.modania.modania_api.exception.BadRequestException;
import cl.modania.modania_api.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/orders")
@Tag(name = "Órdenes", description = "Gestión de órdenes y despachos de Modania Baby")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Registra un pedido en estado PENDING (público o autenticado)",
               description = "No descuenta stock hasta que Mercado Pago confirme el pago.")
    @ApiResponse(responseCode = "201", description = "Orden registrada en estado PENDING")
    @ApiResponse(responseCode = "400", description = "Datos inválidos o producto inexistente")
    @ApiResponse(responseCode = "409", description = "Stock insuficiente")
    public OrderResponse create(@Valid @RequestBody CreateOrderRequest request,
                                @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt) {
        Long userId = (jwt != null) ? Long.valueOf(jwt.getSubject()) : null;
        return orderService.create(request, userId);
    }

    @GetMapping
    @Operation(summary = "Lista todas las órdenes (ADMIN y SELLER)")
    public List<OrderSummaryResponse> findAll() {
        return orderService.findAll();
    }

    @GetMapping("/me")
    @Operation(summary = "Lista las órdenes del usuario autenticado")
    public List<OrderSummaryResponse> findMine(@Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt) {
        return orderService.findMine(Long.valueOf(jwt.getSubject()));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Detalle de una orden")
    public OrderResponse findById(@PathVariable Long id,
                                  @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt) {
        return orderService.findById(id, Long.valueOf(jwt.getSubject()), jwt.getClaimAsString("role"));
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Anula una orden (CANCELLED devuelve el stock si estaba pagada)",
               description = "Los pagos (PAID/FAILED) se confirman automáticamente con Mercado Pago; desde el panel solo se permite anular (CANCELLED).")
    public OrderResponse updateStatus(@PathVariable Long id,
                                      @RequestBody Map<String, String> body) {
        String status = body != null ? body.get("status") : null;
        if (status == null || !"CANCELLED".equalsIgnoreCase(status.trim())) {
            throw new BadRequestException(
                    "El pago se confirma automáticamente con Mercado Pago. Desde el panel solo puedes anular (CANCELLED) una orden.");
        }
        return orderService.updateStatus(id, "CANCELLED");
    }
}
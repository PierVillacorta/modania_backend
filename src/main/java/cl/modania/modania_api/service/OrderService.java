package cl.modania.modania_api.service;

import java.math.BigDecimal;
import java.util.*;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import cl.modania.modania_api.dto.CreateOrderRequest;
import cl.modania.modania_api.dto.OrderResponse;
import cl.modania.modania_api.dto.OrderSummaryResponse;
import cl.modania.modania_api.entity.*;
import cl.modania.modania_api.exception.*;
import cl.modania.modania_api.repository.*;

@Service
public class OrderService {

    private static final String PENDING = "PENDING";
    private static final String PAID = "PAID";
    private static final String FAILED = "FAILED";
    public static final String PAYMENT_METHOD = "MERCADOPAGO";
    private static final String CANCELLED = "CANCELLED";
    private static final Set<String> VALID_STATUSES = Set.of(PENDING, PAID, CANCELLED, FAILED);
    private static final Pattern SIZE_IN_NAME_PATTERN = Pattern.compile("^.*?\\(([^)]+)\\)$");

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final ProductSizeRepository productSizeRepository;
    private final UserRepository userRepository;

    public OrderService(OrderRepository orderRepository,
                        ProductRepository productRepository,
                        ProductSizeRepository productSizeRepository,
                        UserRepository userRepository) {
        this.orderRepository = orderRepository;
        this.productRepository = productRepository;
        this.productSizeRepository = productSizeRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public OrderResponse create(CreateOrderRequest request, Long userId) {
        User user = null;
        if (userId != null) {
            user = userRepository.findById(userId)
                    .orElseThrow(() -> new UnauthorizedException("Usuario no encontrado"));
        }

        List<Long> distinctIds = request.items().stream()
                .map(CreateOrderRequest.OrderItemRequest::productId)
                .distinct()
                .toList();

        Map<Long, Product> products = productRepository.findAllByIdForUpdate(distinctIds).stream()
                .collect(Collectors.toMap(Product::getId, Function.identity()));

        Set<String> seenProductAndSize = new HashSet<>();
        Map<Long, Integer> requestedQtyByProduct = new HashMap<>();
        Map<Long, ProductSize> resolvedSizes = new HashMap<>();
        BigDecimal total = BigDecimal.ZERO;

        for (int i = 0; i < request.items().size(); i++) {
            CreateOrderRequest.OrderItemRequest item = request.items().get(i);
            Product product = products.get(item.productId());
            if (product == null) {
                throw new BadRequestException("El producto " + item.productId() + " no existe");
            }

            String itemDisplayName = (item.productName() != null && !item.productName().isBlank())
                    ? item.productName().trim()
                    : product.getName();

            String uniqueKey = item.productId() + "::" + itemDisplayName;
            if (!seenProductAndSize.add(uniqueKey)) {
                throw new BadRequestException("Hay tallas repetidas para " + itemDisplayName);
            }

            ProductSize targetSize = resolveProductSize(product, item.productSizeId(), itemDisplayName);
            if (targetSize != null) {
                if (targetSize.getStock() < item.quantity()) {
                    throw new ConflictException("Stock insuficiente para " + product.getName()
                            + " en talla " + targetSize.getSizeName()
                            + " (disponible: " + targetSize.getStock() + ")");
                }
                resolvedSizes.put((long) i, targetSize);
            } else {
                int accumulatedQty = requestedQtyByProduct.merge(item.productId(), item.quantity(), Integer::sum);
                if (product.getStock() < accumulatedQty) {
                    throw new ConflictException("Stock insuficiente para " + product.getName()
                            + " (disponible: " + product.getStock() + ")");
                }
            }

            total = total.add(product.getPrice().multiply(BigDecimal.valueOf(item.quantity())));
        }
        String normalizedEmail = request.customerEmail().trim().toLowerCase();

        Order order = new Order(
                user,
                request.customerName().trim(),
                normalizedEmail,
                request.address().trim(),
                request.region().trim(),
                request.commune().trim(),
                blankToNull(request.notes()),
                total,
                PENDING,
                PAYMENT_METHOD);

        for (int i = 0; i < request.items().size(); i++) {
            CreateOrderRequest.OrderItemRequest item = request.items().get(i);
            Product product = products.get(item.productId());
            ProductSize productSize = resolvedSizes.get((long) i);
            String itemDisplayName = (item.productName() != null && !item.productName().isBlank())
                    ? item.productName().trim()
                    : product.getName();

            order.addItem(new OrderItem(product, productSize, itemDisplayName, product.getPrice(), item.quantity()));
        }

        // La orden nace PENDING: el stock se descuenta recién cuando Mercado Pago confirma el pago (PaymentService)
        return OrderResponse.from(orderRepository.save(order));
    }

    // Usado por PaymentService: lectura sin restricción de dueño (el id viene de la back_url / webhook de Mercado Pago)
    @Transactional(readOnly = true)
    public OrderResponse findForPayment(Long id) {
        return OrderResponse.from(orderRepository.findWithItemsById(id)
                .orElseThrow(() -> new NotFoundException("Orden no encontrada")));
    }

    @Transactional
    public OrderResponse updateStatus(Long orderId, String rawStatus) {
        if (rawStatus == null || rawStatus.isBlank()) {
            throw new BadRequestException("El nuevo estado es obligatorio");
        }
        String newStatus = rawStatus.trim().toUpperCase();
        if (!VALID_STATUSES.contains(newStatus)) {
            throw new BadRequestException("Estado inválido: " + newStatus);
        }

        Order order = orderRepository.findWithItemsById(orderId)
                .orElseThrow(() -> new NotFoundException("Orden no encontrada"));

        String currentStatus = order.getStatus();
        if (currentStatus.equals(newStatus)) {
            return OrderResponse.from(order);
        }

        // Pasa a PAID -> descuenta stock de la talla exacta (o reparte entre tallas / producto)
        if (PAID.equals(newStatus) && !PAID.equals(currentStatus)) {
            deductStock(order);
        }

        // Estaba PAID y se cancela -> devuelve el stock a la talla correspondiente
        if (PAID.equals(currentStatus) && CANCELLED.equals(newStatus)) {
            List<Long> distinctIds = order.getItems().stream()
                    .map(i -> i.getProduct().getId())
                    .distinct()
                    .toList();
            Map<Long, Product> products = productRepository.findAllByIdForUpdate(distinctIds).stream()
                    .collect(Collectors.toMap(Product::getId, Function.identity()));

            for (OrderItem item : order.getItems()) {
                Product product = products.get(item.getProduct().getId());
                if (product == null) continue;

                Long sizeId = item.getProductSize() != null ? item.getProductSize().getId() : null;
                ProductSize lockedSize = resolveProductSizeForUpdate(product, sizeId, item.getProductName());

                if (lockedSize != null) {
                    lockedSize.increaseStock(item.getQuantity());
                    product.recalculateTotalStock();
                } else if (!product.getSizes().isEmpty()) {
                    product.getSizes().get(0).increaseStock(item.getQuantity());
                    product.recalculateTotalStock();
                } else {
                    product.increaseStock(item.getQuantity());
                }
                productRepository.save(product);
            }
        }

        order.setStatus(newStatus);
        return OrderResponse.from(orderRepository.save(order));
    }
        

    // Descuenta el stock de cada ítem (de la talla exacta, o de las tallas disponibles si no llegó talla).
    private void deductStock(Order order) {
        List<Long> distinctIds = order.getItems().stream()
                .map(i -> i.getProduct().getId())
                .distinct()
                .toList();
        Map<Long, Product> products = productRepository.findAllByIdForUpdate(distinctIds).stream()
                .collect(Collectors.toMap(Product::getId, Function.identity()));

        for (OrderItem item : order.getItems()) {
            Product product = products.get(item.getProduct().getId());
            if (product == null) {
                throw new BadRequestException("El producto ya no existe en el catálogo");
            }

            Long sizeId = item.getProductSize() != null ? item.getProductSize().getId() : null;
            ProductSize lockedSize = resolveProductSizeForUpdate(product, sizeId, item.getProductName());

            if (lockedSize != null) {
                if (lockedSize.getStock() < item.getQuantity()) {
                    throw new ConflictException("Stock insuficiente para confirmar pago de "
                            + product.getName() + " (" + lockedSize.getSizeName()
                            + ", disponible: " + lockedSize.getStock() + ")");
                }
                lockedSize.decreaseStock(item.getQuantity());
                product.recalculateTotalStock();
            } else {
                if (product.getStock() < item.getQuantity()) {
                    throw new ConflictException("Stock insuficiente para confirmar pago de "
                            + product.getName() + " (disponible: " + product.getStock() + ")");
                }
                if (!product.getSizes().isEmpty()) {
                    int remaining = item.getQuantity();
                    for (ProductSize size : product.getSizes()) {
                        if (remaining <= 0) break;
                        int take = Math.min(size.getStock(), remaining);
                        if (take > 0) {
                            size.decreaseStock(take);
                            remaining -= take;
                        }
                    }
                    product.recalculateTotalStock();
                } else {
                    product.decreaseStock(item.getQuantity());
                }
            }
            productRepository.save(product);
        }
    }

    private ProductSize resolveProductSize(Product product, Long productSizeId, String displayName) {
        if (productSizeId != null) {
            return productSizeRepository.findByIdForUpdate(productSizeId)
                    .filter(ps -> ps.getProduct().getId().equals(product.getId()))
                    .orElseThrow(() -> new BadRequestException("La talla seleccionada no corresponde al producto"));
        }
        String extractedSize = extractSizeName(displayName);
        if (extractedSize != null) {
            Optional<ProductSize> byName = productSizeRepository
                    .findByProductIdAndSizeNameForUpdate(product.getId(), extractedSize);
            if (byName.isPresent()) {
                return byName.get();
            }
        }
        return null;
    }

    private ProductSize resolveProductSizeForUpdate(Product product, Long productSizeId, String displayName) {
        if (productSizeId != null) {
            Optional<ProductSize> byId = productSizeRepository.findByIdForUpdate(productSizeId);
            if (byId.isPresent()) return byId.get();
        }
        String extractedSize = extractSizeName(displayName);
        if (extractedSize != null) {
            return productSizeRepository
                    .findByProductIdAndSizeNameForUpdate(product.getId(), extractedSize)
                    .orElse(null);
        }
        return null;
    }

    private static String extractSizeName(String displayName) {
        if (displayName == null) return null;
        Matcher matcher = SIZE_IN_NAME_PATTERN.matcher(displayName.trim());
        return matcher.matches() ? matcher.group(1).trim() : null;
    }

    @Transactional(readOnly = true)
    public List<OrderSummaryResponse> findAll() {
        return orderRepository.findAll(Sort.by(Sort.Direction.DESC, "id")).stream()
                .map(OrderSummaryResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<OrderSummaryResponse> findMine(Long userId) {
        return orderRepository.findByUserId(userId, Sort.by(Sort.Direction.DESC, "id")).stream()
                .map(OrderSummaryResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public OrderResponse findById(Long id, Long userId, String role) {
        Order order = orderRepository.findWithItemsById(id)
                .orElseThrow(() -> new NotFoundException("Orden no encontrada"));

        boolean staff = "ADMIN".equals(role) || "SELLER".equals(role);
        if (!staff && (order.getUser() == null || !order.getUser().getId().equals(userId))) {
            throw new NotFoundException("Orden no encontrada");
        }
        return OrderResponse.from(order);
    }
        @Transactional
    public void linkGuestOrdersToUser(User user) {
        if (user == null || user.getId() == null || user.getEmail() == null || user.getEmail().isBlank()) {
            return;
        }
        String normalizedEmail = user.getEmail().trim().toLowerCase();
        List<Order> guestOrders = orderRepository
                .findByCustomerEmailIgnoreCaseAndUserIdIsNull(normalizedEmail);

        if (!guestOrders.isEmpty()) {
            for (Order order : guestOrders) {
                order.setUser(user); // Asigna la entidad User completa
            }
            orderRepository.saveAll(guestOrders);
        }
    }


    private static String blankToNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}
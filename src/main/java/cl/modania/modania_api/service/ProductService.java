package cl.modania.modania_api.service;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import cl.modania.modania_api.dto.ProductRequest;
import cl.modania.modania_api.dto.ProductResponse;
import cl.modania.modania_api.entity.Category;
import cl.modania.modania_api.entity.Product;
import cl.modania.modania_api.exception.BadRequestException;
import cl.modania.modania_api.exception.ConflictException;
import cl.modania.modania_api.exception.NotFoundException;
import cl.modania.modania_api.repository.CategoryRepository;
import cl.modania.modania_api.repository.OrderItemRepository;
import cl.modania.modania_api.repository.ProductRepository;

@Service
public class ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final OrderItemRepository orderItemRepository;

    public ProductService(ProductRepository productRepository,
                          CategoryRepository categoryRepository,
                          OrderItemRepository orderItemRepository) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.orderItemRepository = orderItemRepository;
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> findAll() {
        return productRepository.findAll().stream()
                .map(ProductResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public ProductResponse findById(Long id) {
        return productRepository.findById(id)
                .map(ProductResponse::from)
                .orElseThrow(() -> new NotFoundException("Producto no encontrado"));
    }

    @Transactional
    public ProductResponse create(ProductRequest request) {
        Category category = findCategory(request.categoryId());

        if (productRepository.existsByCode(request.code())) {
            throw new ConflictException("Ya existe un producto con ese código");
        }

        BigDecimal validOffer = validateOfferPrice(request.price(), request.offerPrice());

        Product product = new Product(
                request.code(),
                request.name().trim(),
                blankToNull(request.imageUrl()),
                request.stock(),
                request.price(),
                validOffer,
                blankToNull(request.description()),
                category,
                orZero(request.criticalStock()));

        product.syncSizes(request.sizes());

        return ProductResponse.from(productRepository.save(product));
    }

    @Transactional
    public ProductResponse update(Long id, ProductRequest request) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Producto no encontrado"));
        Category category = findCategory(request.categoryId());

        if (productRepository.existsByCodeAndIdNot(request.code(), id)) {
            throw new ConflictException("Ya existe otro producto con ese código");
        }

        BigDecimal validOffer = validateOfferPrice(request.price(), request.offerPrice());

        product.update(
                request.code(),
                request.name().trim(),
                blankToNull(request.imageUrl()),
                request.stock(),
                request.price(),
                validOffer,
                blankToNull(request.description()),
                category,
                orZero(request.criticalStock()));

        product.syncSizes(request.sizes());

        return ProductResponse.from(product);
    }

    @Transactional
    public void delete(Long id) {
        if (!productRepository.existsById(id)) {
            throw new NotFoundException("Producto no encontrado");
        }
        if (orderItemRepository.existsByProductId(id)) {
            throw new ConflictException("No se puede eliminar: el producto tiene ventas registradas");
        }
        productRepository.deleteById(id);
    }

    private static BigDecimal validateOfferPrice(BigDecimal price, BigDecimal offerPrice) {
        if (offerPrice == null || offerPrice.compareTo(BigDecimal.ZERO) <= 0) {
            return null;
        }
        if (offerPrice.compareTo(price) >= 0) {
            throw new BadRequestException("El precio de oferta debe ser menor al precio normal");
        }
        return offerPrice;
    }

    private Category findCategory(Long categoryId) {
        return categoryRepository.findById(categoryId)
                .orElseThrow(() -> new BadRequestException("La categoría indicada no existe"));
    }

    private static String blankToNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }

    private static Integer orZero(Integer value) {
        return value == null ? 0 : value;
    }
}
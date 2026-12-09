package cl.modania.modania_api.entity;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import cl.modania.modania_api.dto.ProductSizeDto;
import jakarta.persistence.*;

@Entity
@Table(name = "products")
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "product_id")
    private Long id;

    @Column(name = "product_code", nullable = false, unique = true, length = 50)
    private String code;

    @Column(name = "product_name", nullable = false, length = 100)
    private String name;

    @Column(name = "image_url", length = 500)
    private String imageUrl;

    @Column(nullable = false)
    private Integer stock;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    @Column(name = "offer_price", precision = 10, scale = 2)
    private BigDecimal offerPrice;

    @Column(length = 500)
    private String description;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    @Column(name = "critical_stock", nullable = false)
    private Integer criticalStock;

    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<ProductSize> sizes = new ArrayList<>();

    protected Product() {
    }

    public Product(String code, String name, String imageUrl, Integer stock, BigDecimal price,
                   BigDecimal offerPrice, String description, Category category, Integer criticalStock) {
        this.code = code;
        this.name = name;
        this.imageUrl = imageUrl;
        this.stock = stock;
        this.price = price;
        this.offerPrice = offerPrice;
        this.description = description;
        this.category = category;
        this.criticalStock = criticalStock;
    }

    public void update(String code, String name, String imageUrl, Integer stock, BigDecimal price,
                       BigDecimal offerPrice, String description, Category category, Integer criticalStock) {
        this.code = code;
        this.name = name;
        this.imageUrl = imageUrl;
        this.stock = stock;
        this.price = price;
        this.offerPrice = offerPrice;
        this.description = description;
        this.category = category;
        this.criticalStock = criticalStock;
    }

    public BigDecimal getEffectivePrice() {
        if (this.offerPrice != null
                && this.offerPrice.compareTo(BigDecimal.ZERO) > 0
                && this.offerPrice.compareTo(this.price) < 0) {
            return this.offerPrice;
        }
        return this.price;
    }

    public void syncSizes(List<ProductSizeDto> incomingSizes) {
        if (incomingSizes == null || incomingSizes.isEmpty()) {
            this.sizes.clear();
            return;
        }

        Map<String, ProductSizeDto> desiredByKey = new LinkedHashMap<>();
        for (ProductSizeDto dto : incomingSizes) {
            String cleanName = dto.sizeName().trim();
            String key = cleanName.toLowerCase(Locale.ROOT);
            desiredByKey.put(key, new ProductSizeDto(dto.productSizeId(), cleanName, dto.stock()));
        }

        this.sizes.removeIf(existing -> !desiredByKey.containsKey(existing.getSizeName().toLowerCase(Locale.ROOT)));

        Map<String, ProductSize> existingByKey = new LinkedHashMap<>();
        for (ProductSize existing : this.sizes) {
            existingByKey.put(existing.getSizeName().toLowerCase(Locale.ROOT), existing);
        }

        for (Map.Entry<String, ProductSizeDto> entry : desiredByKey.entrySet()) {
            ProductSize existing = existingByKey.get(entry.getKey());
            if (existing != null) {
                existing.setStock(entry.getValue().stock());
            } else {
                this.sizes.add(new ProductSize(this, entry.getValue().sizeName(), entry.getValue().stock()));
            }
        }

        recalculateTotalStock();
    }

    public void recalculateTotalStock() {
        if (!this.sizes.isEmpty()) {
            this.stock = this.sizes.stream().mapToInt(ProductSize::getStock).sum();
        }
    }

    public void decreaseStock(int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("La cantidad debe ser mayor a 0");
        }
        if (this.stock < quantity) {
            throw new IllegalStateException("Stock insuficiente para " + this.name);
        }
        this.stock -= quantity;
    }

    public void increaseStock(int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("La cantidad debe ser mayor a 0");
        }
        this.stock += quantity;
    }

    public Long getId() { return id; }
    public String getCode() { return code; }
    public String getName() { return name; }
    public String getImageUrl() { return imageUrl; }
    public Integer getStock() { return stock; }
    public BigDecimal getPrice() { return price; }
    public BigDecimal getOfferPrice() { return offerPrice; }
    public String getDescription() { return description; }
    public Category getCategory() { return category; }
    public Integer getCriticalStock() { return criticalStock; }
    public List<ProductSize> getSizes() { return sizes; }
}
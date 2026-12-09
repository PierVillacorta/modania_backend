package cl.modania.modania_api.entity;

import jakarta.persistence.*;

@Entity
@Table(
    name = "product_sizes",
    uniqueConstraints = @UniqueConstraint(columnNames = {"product_id", "size_name"})
)
public class ProductSize {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "product_size_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(name = "size_name", nullable = false, length = 60)
    private String sizeName;

    @Column(nullable = false)
    private Integer stock;

    protected ProductSize() {
    }

    public ProductSize(Product product, String sizeName, Integer stock) {
        this.product = product;
        this.sizeName = sizeName;
        this.stock = stock;
    }

    public void setStock(Integer stock) {
        if (stock == null || stock < 0) {
            throw new IllegalArgumentException("El stock de la talla no puede ser negativo");
        }
        this.stock = stock;
    }

    public void decreaseStock(int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("La cantidad debe ser mayor a 0");
        }
        if (this.stock < quantity) {
            throw new IllegalStateException("Stock insuficiente para " + this.product.getName() + " (" + this.sizeName + ")");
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
    public Product getProduct() { return product; }
    public String getSizeName() { return sizeName; }
    public Integer getStock() { return stock; }
}
package cl.modania.modania_api.dto;

import java.math.BigDecimal;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;

import cl.modania.modania_api.entity.Product;

public record ProductResponse(
        @JsonProperty("product_id") Long productId,
        @JsonProperty("product_code") String productCode,
        @JsonProperty("product_name") String productName,
        @JsonProperty("image_url") String imageUrl,
        Integer stock,
        BigDecimal price,
        @JsonProperty("offer_price") BigDecimal offerPrice,
        String description,
        List<ProductSizeDto> sizes,
        @JsonProperty("category_id") Long categoryId,
        @JsonProperty("critical_stock") Integer criticalStock) {

    public static ProductResponse from(Product p) {
        List<ProductSizeDto> sizeList = p.getSizes() == null
                ? List.of()
                : p.getSizes().stream().map(ProductSizeDto::from).toList();

        return new ProductResponse(
                p.getId(),
                p.getCode(),
                p.getName(),
                p.getImageUrl(),
                p.getStock(),
                p.getPrice(),
                p.getOfferPrice(),
                p.getDescription(),
                sizeList,
                p.getCategory().getId(),
                p.getCriticalStock());
    }
}
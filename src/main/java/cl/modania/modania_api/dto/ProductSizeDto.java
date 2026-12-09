package cl.modania.modania_api.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import cl.modania.modania_api.entity.ProductSize;
import jakarta.validation.constraints.*;

public record ProductSizeDto(
        @JsonProperty("product_size_id") Long productSizeId,

        @JsonProperty("size_name")
        @NotBlank(message = "El nombre de la talla es obligatorio")
        @Size(max = 60, message = "La talla no puede superar los 60 caracteres")
        String sizeName,

        @NotNull(message = "El stock de la talla es obligatorio")
        @Min(value = 0, message = "El stock de la talla no puede ser negativo")
        Integer stock) {

    public static ProductSizeDto from(ProductSize ps) {
        return new ProductSizeDto(ps.getId(), ps.getSizeName(), ps.getStock());
    }
}
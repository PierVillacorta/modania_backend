package cl.modania.modania_api.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import cl.modania.modania_api.entity.Category;

public record CategoryResponse(
        @JsonProperty("category_id") Long categoryId,
        @JsonProperty("category_name") String categoryName) {

    public static CategoryResponse from(Category c) {
        return new CategoryResponse(c.getId(), c.getName());
    }
}
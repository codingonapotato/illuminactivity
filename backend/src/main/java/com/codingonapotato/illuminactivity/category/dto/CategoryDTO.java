package com.codingonapotato.illuminactivity.category.dto;

import com.codingonapotato.illuminactivity.category.Category;

public record CategoryDTO(String id, String name, String colour) {
    public static CategoryDTO from(Category category) {
        return new CategoryDTO(category.getId().toString(), category.getName(), category.getColour());
    }
}

package com.codingonapotato.illuminactivity.category.dto;

import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;

/**
 * Fields are optional: an omitted field is null, whereas an explicit JSON null is rejected. This is not a record because
 * Jackson does not distinguish the two cases for record components
 */
public class UpdateCategoryDTO {
    @JsonSetter(nulls = Nulls.FAIL)
    private String name;

    @JsonSetter(nulls = Nulls.FAIL)
    private String colour;

    /**
     * @return new name, or null to keep the current one
     */
    public String name() {
        return name;
    }

    /**
     * @return new colour, or null to keep the current one
     */
    public String colour() {
        return colour;
    }
}

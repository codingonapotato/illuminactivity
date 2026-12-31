package com.codingonapotato.illuminactivity.usage.dto;

import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;

/**
 * Fields are optional: an omitted field is null, whereas an explicit JSON null is rejected. This is not a record because
 * Jackson does not distinguish the two cases for record components
 */
public class UpdateUsageDTO {
    @JsonSetter(nulls = Nulls.FAIL)
    private String startTime;

    @JsonSetter(nulls = Nulls.FAIL)
    private String endTime;

    /**
     * @return new start time, or null to keep the current one
     */
    public String startTime() {
        return startTime;
    }

    /**
     * @return new end time, or null to keep the current one
     */
    public String endTime() {
        return endTime;
    }
}

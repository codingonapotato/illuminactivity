package com.codingonapotato.illuminactivity.application.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public enum CategoryAction {
    @JsonProperty("add")
    ADD,
    @JsonProperty("remove")
    REMOVE
}

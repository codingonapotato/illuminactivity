package com.codingonapotato.illuminactivity.rest.dto;

/**
 * Body of every 4xx and 5xx response
 * @param error description of why the operation failed
 */
public record ErrorDTO(String error) { }

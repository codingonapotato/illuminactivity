package com.codingonapotato.illuminactivity.rest;

import static org.hamcrest.Matchers.aMapWithSize;
import static org.hamcrest.Matchers.blankString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import java.time.Instant;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import com.codingonapotato.illuminactivity.application.Application;
import com.codingonapotato.illuminactivity.category.Category;

/**
 * Base for @WebMvcTest classes, which load a controller and the web layer but neither services nor a database.
 * StrictJsonCustomizer is imported because @WebMvcTest does not pick up arbitrary components
 */
@Import(StrictJsonCustomizer.class)
public abstract class RestEndpointTest {
    protected static final String COLOUR = "#eb4034";
    protected static final RuntimeException UNEXPECTED_EXCEPTION = new IllegalStateException("secret");

    @Autowired
    private MockMvc mockMvc;

    protected ResultActions send(MockHttpServletRequestBuilder request) throws Exception {
        return mockMvc.perform(request);
    }

    protected ResultActions send(MockHttpServletRequestBuilder request, String json) throws Exception {
        return mockMvc.perform(request.contentType(MediaType.APPLICATION_JSON).content(json));
    }

    protected static void expectError(ResultActions result, HttpStatus status) throws Exception {
        result.andExpect(status().is(status.value()))
            .andExpect(jsonPath("$", aMapWithSize(1)))
            .andExpect(jsonPath("$.error", not(blankString())));
    }

    /**
     * Expect a 500 whose fixed message reveals nothing about UNEXPECTED_EXCEPTION
     */
    protected static void expectUnexpectedError(ResultActions result) throws Exception {
        expectError(result, HttpStatus.INTERNAL_SERVER_ERROR);
        result.andExpect(jsonPath("$.error").value("An unexpected error occurred"));
    }

    protected static void expectCreated(ResultActions result, UUID id) throws Exception {
        result.andExpect(status().isCreated())
            .andExpect(jsonPath("$", aMapWithSize(1)))
            .andExpect(jsonPath("$.id").value(id.toString()));
    }

    protected static Application createApplication(String path, String name) {
        return assignId(new Application(path, name, false));
    }

    protected static Category createCategory(String name) {
        return assignId(new Category(name, COLOUR));
    }

    protected static Category createDeletedCategory(String name) {
        Category category = createCategory(name);
        category.setDeletedAt(Instant.parse("2026-01-01T00:00:00Z"));
        return category;
    }

    /**
     * Entities have no id setter because the persistence layer, which these tests do not load, generates the id
     */
    protected static <T> T assignId(T entity) {
        ReflectionTestUtils.setField(entity, "id", UUID.randomUUID());
        return entity;
    }
}

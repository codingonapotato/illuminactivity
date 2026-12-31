package com.codingonapotato.illuminactivity.category;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import com.codingonapotato.illuminactivity.category.exception.InvalidColourException;
import com.codingonapotato.illuminactivity.category.exception.InvalidNameException;
import com.codingonapotato.illuminactivity.rest.RestEndpointTest;

@WebMvcTest(CategoryController.class)
public class CategoryControllerTests extends RestEndpointTest {
    private static final String BODY = "{\"name\": \"%s\", \"colour\": \"%s\"}";

    @MockitoBean
    private CategoryService categoryService;

    private Category active;
    private Category deleted;

    @BeforeEach
    void setup() {
        active = createCategory("productivity");
        deleted = createDeletedCategory("entertainment");
        for (Category category : List.of(active, deleted)) {
            when(categoryService.findById(category.getId())).thenReturn(Optional.of(category));
            when(categoryService.categoryNameExists(category.getName())).thenReturn(true);
        }
    }

    @Nested
    class GetCategoriesTests {
        @Test
        @DisplayName("Expect 200 with only the active categories")
        void shouldReturnCategories() throws Exception {
            when(categoryService.getCategories()).thenReturn(List.of(active));

            send(get("/categories")).andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(active.getId().toString()))
                .andExpect(jsonPath("$[0].name").value("productivity"))
                .andExpect(jsonPath("$[0].colour").value(COLOUR));
        }

        @Test
        @DisplayName("Expect 500 without exposing implementation details on unexpected server-side exceptions")
        void shouldHideUnexpectedExceptionDetails() throws Exception {
            when(categoryService.getCategories()).thenThrow(UNEXPECTED_EXCEPTION);

            expectUnexpectedError(send(get("/categories")));
        }
    }

    @Nested
    class CreateCategoryTests {
        @Test
        @DisplayName("Expect 201 with the id of the created category")
        void shouldCreateCategory() throws Exception {
            UUID id = UUID.randomUUID();
            when(categoryService.createCategory("wedding planning", "#FFFFFF")).thenReturn(id);

            expectCreated(send(post("/categories"), BODY.formatted("wedding planning", "#FFFFFF")), id);
        }

        @ParameterizedTest
        @ValueSource(strings = {"productivity", "entertainment"})
        @DisplayName("Expect 400 on the name of an active or soft-deleted category")
        void shouldRejectDuplicateName(String name) throws Exception {
            expectError(send(post("/categories"), BODY.formatted(name, "#FFFFFF")), HttpStatus.BAD_REQUEST);
            verify(categoryService, never()).createCategory(any(), any());
        }

        @Test
        @DisplayName("Expect 400 on an invalid name or colour")
        void shouldRejectInvalidNameOrColour() throws Exception {
            when(categoryService.createCategory("abc", "#FFFFFF")).thenThrow(new InvalidNameException());
            when(categoryService.createCategory("wedding planning", "red")).thenThrow(new InvalidColourException());

            expectError(send(post("/categories"), BODY.formatted("abc", "#FFFFFF")), HttpStatus.BAD_REQUEST);
            expectError(send(post("/categories"), BODY.formatted("wedding planning", "red")), HttpStatus.BAD_REQUEST);
        }

        @ParameterizedTest
        @ValueSource(strings = {"", "{}", "[]", "{\"name\": \"wedding planning\"}", "{\"colour\": \"#FFFFFF\"}",
            "{\"name\": null, \"colour\": \"#FFFFFF\"}",
            "{\"name\": \"wedding planning\", \"colour\": \"#FFFFFF\", \"extra\": 1}"})
        @DisplayName("Expect 400 on malformed request body")
        void shouldRejectMalformedBody(String body) throws Exception {
            expectError(send(post("/categories"), body), HttpStatus.BAD_REQUEST);
            verify(categoryService, never()).createCategory(any(), any());
        }

        @Test
        @DisplayName("Expect 500 without exposing implementation details on unexpected server-side exceptions")
        void shouldHideUnexpectedExceptionDetails() throws Exception {
            when(categoryService.createCategory(any(), any())).thenThrow(UNEXPECTED_EXCEPTION);

            expectUnexpectedError(send(post("/categories"), BODY.formatted("wedding planning", "#FFFFFF")));
        }
    }

    @Nested
    class UpdateCategoryTests {
        @ParameterizedTest
        @CsvSource(delimiter = '|', quoteCharacter = '`', value = {
            "{\"name\": \"wedding planning\"}                          | wedding planning | #eb4034",
            "{\"colour\": \"#FFFFFF\"}                                 | productivity     | #FFFFFF",
            "{\"name\": \"wedding planning\", \"colour\": \"#FFFFFF\"} | wedding planning | #FFFFFF",
            "{\"name\": \"productivity\", \"colour\": \"#FFFFFF\"}     | productivity     | #FFFFFF",
            "{}                                                        | productivity     | #eb4034"
        })
        @DisplayName("Expect 200 on successful update of the supplied fields, including when the name is the category's current one")
        void shouldUpdateSuppliedFields(String body, String expectedName, String expectedColour) throws Exception {
            send(patch("/categories/{id}", active.getId()), body).andExpect(status().isOk());

            verify(categoryService).editCategory(active, expectedName, expectedColour);
        }

        @Test
        @DisplayName("Expect 400 on the name of another category, including soft-deleted ones")
        void shouldRejectDuplicateName() throws Exception {
            expectError(send(patch("/categories/{id}", active.getId()), "{\"name\": \"entertainment\"}"),
                HttpStatus.BAD_REQUEST);
            verifyNoEdits();
        }

        @Test
        @DisplayName("Expect 400 on an invalid name or colour")
        void shouldRejectInvalidNameOrColour() throws Exception {
            doThrow(new InvalidNameException()).when(categoryService).editCategory(active, "abc", COLOUR);
            doThrow(new InvalidColourException()).when(categoryService).editCategory(active, "productivity", "red");

            expectError(send(patch("/categories/{id}", active.getId()), "{\"name\": \"abc\"}"), HttpStatus.BAD_REQUEST);
            expectError(send(patch("/categories/{id}", active.getId()), "{\"colour\": \"red\"}"), HttpStatus.BAD_REQUEST);
        }

        @ParameterizedTest
        @ValueSource(strings = {"", "[]", "{\"name\": null}", "{\"colour\": null}", "{\"name\": 12345}",
            "{\"id\": \"abc\"}"})
        @DisplayName("Expect 400 on malformed request body")
        void shouldRejectMalformedBody(String body) throws Exception {
            expectError(send(patch("/categories/{id}", active.getId()), body), HttpStatus.BAD_REQUEST);
            verifyNoEdits();
        }

        @Test
        @DisplayName("Expect 404 on a missing or soft-deleted category")
        void shouldReturnNotFound() throws Exception {
            for (Object id : List.of(UUID.randomUUID(), "abc", deleted.getId()))
                expectError(send(patch("/categories/{id}", id), "{\"colour\": \"#FFFFFF\"}"), HttpStatus.NOT_FOUND);
            verifyNoEdits();
        }

        @Test
        @DisplayName("Expect 500 without exposing implementation details on unexpected server-side exceptions")
        void shouldHideUnexpectedExceptionDetails() throws Exception {
            doThrow(UNEXPECTED_EXCEPTION).when(categoryService).editCategory(any(), any(), any());

            expectUnexpectedError(send(patch("/categories/{id}", active.getId()), "{}"));
        }

        private void verifyNoEdits() {
            verify(categoryService, never()).editCategory(any(), any(), any());
        }
    }

    @Nested
    class DeleteCategoryTests {
        @Test
        @DisplayName("Expect 200 on deletion of an active or already soft-deleted category")
        void shouldDeleteCategory() throws Exception {
            for (Category category : List.of(active, deleted)) {
                send(delete("/categories/{id}", category.getId())).andExpect(status().isOk());
                verify(categoryService).deleteCategory(category);
            }
        }

        @ParameterizedTest
        @ValueSource(strings = {"6f1c1c0e-0000-4000-8000-000000000000", "abc"})
        @DisplayName("Expect 404 on a category that does not exist")
        void shouldReturnNotFound(String id) throws Exception {
            expectError(send(delete("/categories/{id}", id)), HttpStatus.NOT_FOUND);
            verify(categoryService, never()).deleteCategory(any());
        }

        @Test
        @DisplayName("Expect 500 without exposing implementation details on unexpected server-side exceptions")
        void shouldHideUnexpectedExceptionDetails() throws Exception {
            doThrow(UNEXPECTED_EXCEPTION).when(categoryService).deleteCategory(active);

            expectUnexpectedError(send(delete("/categories/{id}", active.getId())));
        }
    }
}

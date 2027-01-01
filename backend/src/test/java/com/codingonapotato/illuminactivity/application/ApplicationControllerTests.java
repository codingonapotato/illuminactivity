package com.codingonapotato.illuminactivity.application;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.ResultActions;
import com.codingonapotato.illuminactivity.application.exception.DuplicateApplicationCategoryException;
import com.codingonapotato.illuminactivity.application.exception.DuplicateApplicationException;
import com.codingonapotato.illuminactivity.application.exception.InactiveApplicationCategoryException;
import com.codingonapotato.illuminactivity.category.Category;
import com.codingonapotato.illuminactivity.category.CategoryService;
import com.codingonapotato.illuminactivity.rest.RestEndpointTest;

@WebMvcTest(ApplicationController.class)
public class ApplicationControllerTests extends RestEndpointTest {
    private static final String BLITZ_PATH = "C:\\Example\\blitz.exe";
    private static final String CHROME_PATH = "C:\\Example\\chrome.exe";
    private static final String CHROME_BODY = """
        {"path": "C:\\\\Example\\\\chrome.exe", "product_name": "Google Chrome", "tracked": %s}""";

    @MockitoBean
    private ApplicationService applicationService;

    @MockitoBean
    private CategoryService categoryService;

    private Application blitz;

    @BeforeEach
    void setup() {
        blitz = createApplication(BLITZ_PATH, "Blitz");
        when(applicationService.findById(blitz.getId())).thenReturn(Optional.of(blitz));
    }

    @Nested
    class GetApplicationsTests {
        @ParameterizedTest
        @ValueSource(strings = {"/applications", "/applications?foreground=false"})
        @DisplayName("Expect 200 with all applications, using an empty id for those that are not persisted")
        void shouldReturnAllApplications(String url) throws Exception {
            Application unpersisted = new Application(CHROME_PATH, "chrome", false);
            when(applicationService.getAllApplications()).thenReturn(List.of(blitz, unpersisted));

            send(get(url)).andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].id").value(blitz.getId().toString()))
                .andExpect(jsonPath("$[0].path").value(BLITZ_PATH))
                .andExpect(jsonPath("$[0].name").value("Blitz"))
                .andExpect(jsonPath("$[0].tracked").value(false))
                .andExpect(jsonPath("$[1].id").value(""))
                .andExpect(jsonPath("$[1].path").value(CHROME_PATH));
        }

        @ParameterizedTest
        @ValueSource(strings = {"foreground=true", "foreground=true&other=1", "foreground=true&foreground=false"})
        @DisplayName("Expect 200 with only the foreground application, ignoring unknown and repeated query parameters")
        void shouldReturnForegroundApplication(String query) throws Exception {
            when(applicationService.getForegroundApplication()).thenReturn(Optional.of(blitz));

            send(get("/applications?" + query)).andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(blitz.getId().toString()));
        }

        @Test
        @DisplayName("Expect 200 with an empty list when no window is in the foreground")
        void shouldReturnEmptyListWithoutForegroundApplication() throws Exception {
            when(applicationService.getForegroundApplication()).thenReturn(Optional.empty());

            send(get("/applications?foreground=true")).andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
        }

        @Test
        @DisplayName("Expect 400 on a foreground value that is not a boolean")
        void shouldRejectMalformedForeground() throws Exception {
            send(get("/applications?foreground=abc")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("'foreground' has an invalid value"));
        }

        @Test
        @DisplayName("Expect 500 without exposing implementation details on unexpected server-side exceptions")
        void shouldHideUnexpectedExceptionDetails() throws Exception {
            when(applicationService.getAllApplications()).thenThrow(UNEXPECTED_EXCEPTION);

            expectUnexpectedError(send(get("/applications")));
        }
    }

    @Nested
    class CreateApplicationTests {
        @ParameterizedTest
        @ValueSource(booleans = {true, false})
        @DisplayName("Expect 201 with the id of the created application")
        void shouldCreateApplication(boolean tracked) throws Exception {
            UUID id = UUID.randomUUID();
            when(applicationService.createApplication(CHROME_PATH, "Google Chrome", tracked)).thenReturn(id);

            expectCreated(send(post("/applications"), CHROME_BODY.formatted(tracked)), id);
        }

        @Test
        @DisplayName("Expect 400 on a path that is already persisted")
        void shouldRejectDuplicatePath() throws Exception {
            when(applicationService.createApplication(CHROME_PATH, "Google Chrome", true))
                .thenThrow(new DuplicateApplicationException(CHROME_PATH));

            expectError(send(post("/applications"), CHROME_BODY.formatted(true)), HttpStatus.BAD_REQUEST);
        }

        @Test
        @DisplayName("Expect 400 naming every invalid field")
        void shouldDescribeInvalidFields() throws Exception {
            send(post("/applications"), "{\"path\": \" \"}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value(
                    "'path' must not be blank, 'productName' must not be blank, 'tracked' must not be null"));
        }

        @ParameterizedTest
        @ValueSource(strings = {"", "{",
            "{\"path\": \"a\", \"product_name\": \"a\", \"tracked\": \"banana\"}",
            "{\"path\": \"a\", \"product_name\": \"a\", \"tracked\": true, \"extra\": 1}"})
        @DisplayName("Expect 400 without implementation details on an unreadable request body")
        void shouldHideReasonForUnreadableBody(String body) throws Exception {
            send(post("/applications"), body).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Malformed request body"));
        }

        @ParameterizedTest
        @ValueSource(strings = {"", "null", "[]", "{", "{}",
            "{\"product_name\": \"a\", \"tracked\": true}",
            "{\"path\": \"a\", \"tracked\": true}",
            "{\"path\": \"a\", \"product_name\": \"a\"}",
            "{\"path\": null, \"product_name\": \"a\", \"tracked\": true}",
            "{\"path\": \" \", \"product_name\": \"a\", \"tracked\": true}",
            "{\"path\": 1, \"product_name\": \"a\", \"tracked\": true}",
            "{\"path\": \"a\", \"product_name\": \"\", \"tracked\": true}",
            "{\"path\": \"a\", \"product_name\": \"a\", \"tracked\": null}",
            "{\"path\": \"a\", \"product_name\": \"a\", \"tracked\": \"true\"}",
            "{\"path\": \"a\", \"product_name\": \"a\", \"tracked\": true, \"extra\": 1}"})
        @DisplayName("Expect 400 on malformed request body")
        void shouldRejectMalformedBody(String body) throws Exception {
            expectError(send(post("/applications"), body), HttpStatus.BAD_REQUEST);
            verifyNoInteractions(applicationService);
        }

        @Test
        @DisplayName("Expect 500 without exposing implementation details on unexpected server-side exceptions")
        void shouldHideUnexpectedExceptionDetails() throws Exception {
            when(applicationService.createApplication(any(), any(), any())).thenThrow(UNEXPECTED_EXCEPTION);

            expectUnexpectedError(send(post("/applications"), CHROME_BODY.formatted(true)));
        }
    }

    @Nested
    class UpdateApplicationsTests {
        @Test
        @DisplayName("Expect 200 on successful update of every listed application")
        void shouldUpdateApplications() throws Exception {
            Application chrome = createApplication(CHROME_PATH, "Chrome");
            when(applicationService.findById(chrome.getId())).thenReturn(Optional.of(chrome));

            send(patch("/applications"),
                "[%s, %s]".formatted(createUpdate(blitz.getId(), true), createUpdate(chrome.getId(), false)))
                .andExpect(status().isOk());

            verify(applicationService).setApplicationsTracked(Map.of(blitz, true, chrome, false));
        }

        @Test
        @DisplayName("Expect 400 and no updates on an application that does not exist")
        void shouldRejectUnknownApplication() throws Exception {
            String body = "[%s, %s]".formatted(createUpdate(blitz.getId(), true), createUpdate(UUID.randomUUID(), true));

            expectError(send(patch("/applications"), body), HttpStatus.BAD_REQUEST);
            verify(applicationService, never()).setApplicationsTracked(any());
        }

        @ParameterizedTest
        @ValueSource(strings = {"{}", "[null]", "[{}]", "[{\"id\": \"ID\"}]", "[{\"id\": \"ID\", \"tracked\": null}]",
            "[{\"id\": \"ID\", \"tracked\": \"true\"}]", "[{\"id\": \"ID\", \"tracked\": 1}]",
            "[{\"id\": \"abc\", \"tracked\": true}]", "[{\"id\": \"ID\", \"tracked\": true, \"name\": \"a\"}]"})
        @DisplayName("Expect 400 on malformed request body")
        void shouldRejectMalformedBody(String body) throws Exception {
            expectError(send(patch("/applications"), body.replace("ID", blitz.getId().toString())), HttpStatus.BAD_REQUEST);
            verify(applicationService, never()).setApplicationsTracked(any());
        }

        @Test
        @DisplayName("Expect 400 describing invalid array elements")
        void shouldDescribeInvalidElements() throws Exception {
            send(patch("/applications"), "[{}, {}]").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("'id' must not be null, 'tracked' must not be null"));
            send(patch("/applications"), "[null]").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Array element must not be null"));
        }

        @Test
        @DisplayName("Expect 500 without exposing implementation details on unexpected server-side exceptions")
        void shouldHideUnexpectedExceptionDetails() throws Exception {
            doThrow(UNEXPECTED_EXCEPTION).when(applicationService).setApplicationsTracked(any());

            expectUnexpectedError(send(patch("/applications"), "[%s]".formatted(createUpdate(blitz.getId(), true))));
        }

        private String createUpdate(UUID id, boolean tracked) {
            return "{\"id\": \"%s\", \"tracked\": %s}".formatted(id, tracked);
        }
    }

    @Nested
    class GetCategoriesTests {
        @Test
        @DisplayName("Expect 200 with the active categories of the application")
        void shouldReturnActiveCategories() throws Exception {
            Category active = createCategory("productivity");
            when(applicationService.getActiveCategories(blitz)).thenReturn(List.of(active));

            send(get("/applications/{id}/categories", blitz.getId())).andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(active.getId().toString()))
                .andExpect(jsonPath("$[0].name").value("productivity"))
                .andExpect(jsonPath("$[0].colour").value(COLOUR));
        }

        @ParameterizedTest
        @ValueSource(strings = {"6f1c1c0e-0000-4000-8000-000000000000", "abc"})
        @DisplayName("Expect 404 on an application that does not exist")
        void shouldReturnNotFound(String id) throws Exception {
            expectError(send(get("/applications/{id}/categories", id)), HttpStatus.NOT_FOUND);
        }

        @Test
        @DisplayName("Expect 500 without exposing implementation details on unexpected server-side exceptions")
        void shouldHideUnexpectedExceptionDetails() throws Exception {
            when(applicationService.getActiveCategories(blitz)).thenThrow(UNEXPECTED_EXCEPTION);

            expectUnexpectedError(send(get("/applications/{id}/categories", blitz.getId())));
        }
    }

    @Nested
    class UpdateCategoriesTests {
        private Category assigned;
        private Category unassigned;

        @BeforeEach
        void setupCategories() {
            assigned = createCategory("productivity");
            unassigned = createCategory("entertainment");
            when(categoryService.findById(assigned.getId())).thenReturn(Optional.of(assigned));
            when(categoryService.findById(unassigned.getId())).thenReturn(Optional.of(unassigned));
        }

        @Test
        @DisplayName("Expect 200 on successful addition and removal of categories")
        void shouldAddAndRemove() throws Exception {
            sendUpdates(createUpdate(unassigned, "add"), createUpdate(assigned, "remove")).andExpect(status().isOk());

            verify(applicationService).updateCategories(blitz, List.of(unassigned), List.of(assigned));
        }

        @Test
        @DisplayName("Expect 400 and no updates on a missing or soft-deleted category")
        void shouldRejectInactiveCategory() throws Exception {
            Category missing = createCategory("not persisted");
            Category deleted = createDeletedCategory("wedding planning");
            when(categoryService.findById(deleted.getId())).thenReturn(Optional.of(deleted));

            for (Category invalid : List.of(missing, deleted))
                expectError(sendUpdates(createUpdate(unassigned, "add"), createUpdate(invalid, "add")),
                    HttpStatus.BAD_REQUEST);
            verifyNoUpdates();
        }

        @Test
        @DisplayName("Expect 400 on multiple actions on the same category")
        void shouldRejectRepeatedCategory() throws Exception {
            expectError(sendUpdates(createUpdate(unassigned, "add"), createUpdate(unassigned, "remove")),
                HttpStatus.BAD_REQUEST);
            verifyNoUpdates();
        }

        @Test
        @DisplayName("Expect 400 on adding an assigned category or removing an unassigned one")
        void shouldRejectRedundantUpdates() throws Exception {
            doThrow(new DuplicateApplicationCategoryException(new ApplicationHasCategory(blitz, assigned)))
                .when(applicationService).updateCategories(blitz, List.of(assigned), List.of());
            doThrow(new InactiveApplicationCategoryException(new ApplicationHasCategory(blitz, unassigned)))
                .when(applicationService).updateCategories(blitz, List.of(), List.of(unassigned));

            expectError(sendUpdates(createUpdate(assigned, "add")), HttpStatus.BAD_REQUEST);
            expectError(sendUpdates(createUpdate(unassigned, "remove")), HttpStatus.BAD_REQUEST);
        }

        @ParameterizedTest
        @ValueSource(strings = {"{}", "[null]", "[{\"categoryId\": \"ID\"}]", "[{\"action\": \"add\"}]",
            "[{\"categoryId\": \"ID\", \"action\": \"ADD\"}]", "[{\"categoryId\": \"ID\", \"action\": \"replace\"}]",
            "[{\"categoryId\": \"ID\", \"action\": 0}]", "[{\"categoryId\": \"ID\", \"action\": \"\"}]",
            "[{\"categoryId\": \"ID\", \"action\": null}]",
            "[{\"categoryId\": \"ID\", \"action\": \"add\", \"extra\": 1}]"})
        @DisplayName("Expect 400 on malformed request body")
        void shouldRejectMalformedBody(String body) throws Exception {
            expectError(send(patch("/applications/{id}/categories", blitz.getId()),
                body.replace("ID", unassigned.getId().toString())), HttpStatus.BAD_REQUEST);
            verifyNoUpdates();
        }

        @ParameterizedTest
        @ValueSource(strings = {"6f1c1c0e-0000-4000-8000-000000000000", "abc"})
        @DisplayName("Expect 404 on an application that does not exist")
        void shouldReturnNotFound(String id) throws Exception {
            expectError(send(patch("/applications/{id}/categories", id), "[]"), HttpStatus.NOT_FOUND);
        }

        @Test
        @DisplayName("Expect 500 without exposing implementation details on unexpected server-side exceptions")
        void shouldHideUnexpectedExceptionDetails() throws Exception {
            doThrow(UNEXPECTED_EXCEPTION).when(applicationService).updateCategories(any(), any(), any());

            expectUnexpectedError(sendUpdates(createUpdate(unassigned, "add")));
        }

        private ResultActions sendUpdates(String... updates) throws Exception {
            return send(patch("/applications/{id}/categories", blitz.getId()), "[" + String.join(",", updates) + "]");
        }

        private String createUpdate(Category category, String action) {
            return "{\"categoryId\": \"%s\", \"action\": \"%s\"}".formatted(category.getId(), action);
        }

        private void verifyNoUpdates() {
            verify(applicationService, never()).updateCategories(any(), any(), any());
        }
    }
}

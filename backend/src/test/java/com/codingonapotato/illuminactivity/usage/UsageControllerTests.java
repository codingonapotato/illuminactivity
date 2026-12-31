package com.codingonapotato.illuminactivity.usage;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.startsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.TimeZone;
import java.util.UUID;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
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
import com.codingonapotato.illuminactivity.application.Application;
import com.codingonapotato.illuminactivity.application.ApplicationHasCategory;
import com.codingonapotato.illuminactivity.application.ApplicationService;
import com.codingonapotato.illuminactivity.category.Category;
import com.codingonapotato.illuminactivity.rest.RestEndpointTest;
import com.codingonapotato.illuminactivity.usage.exception.DuplicateUsageException;
import com.codingonapotato.illuminactivity.usage.exception.UsageDateTimeException;

@WebMvcTest(UsageController.class)
public class UsageControllerTests extends RestEndpointTest {
    private static final Instant START = Instant.parse("2026-01-01T10:50:00Z");
    private static final Instant END = Instant.parse("2026-01-01T11:00:00Z");

    @MockitoBean
    private UsageService usageService;

    @MockitoBean
    private ApplicationService applicationService;

    private Application application;
    private Category category;
    private ApplicationHasCategory relationship;
    private Usage usage;

    @BeforeEach
    void setup() {
        application = createApplication("C:\\Example\\blitz.exe", "Blitz");
        category = createCategory("productivity");
        relationship = assignId(new ApplicationHasCategory(application, category));
        usage = assignId(new Usage(relationship, START, END));
        when(applicationService.findById(application.getId())).thenReturn(Optional.of(application));
        when(applicationService.getAllCategories(application)).thenReturn(List.of(category));
        when(usageService.findById(usage.getId())).thenReturn(Optional.of(usage));
    }

    @Nested
    class GetUsagesTests {
        private static final LocalDate LOCAL_DAY = LocalDate.of(2026, 1, 1);
        private static final TimeZone ORIGINAL_TIME_ZONE = TimeZone.getDefault();

        @BeforeAll
        static void useTimeZoneOtherThanUtc() {
            TimeZone.setDefault(TimeZone.getTimeZone("America/Vancouver"));
        }

        @AfterAll
        static void restoreTimeZone() {
            TimeZone.setDefault(ORIGINAL_TIME_ZONE);
        }

        @ParameterizedTest
        @ValueSource(strings = {"2026-01-01T08:00:00.00Z", "2026-01-01T20:15:30.00Z", "2026-01-02T07:59:59.99Z"})
        @DisplayName("Expect 200 with the usages of the local day that contains the instant")
        void shouldReturnUsagesOnLocalDay(String on) throws Exception {
            // January 1st in Vancouver (UTC-8)
            when(usageService.getUsage(LOCAL_DAY)).thenReturn(List.of(usage));

            send(get("/usages").param("on", on)).andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(usage.getId().toString()));
        }

        @Test
        @DisplayName("Expect 200 with the usages between two instants")
        void shouldReturnUsagesInRange() throws Exception {
            when(usageService.getUsage(START, END)).thenReturn(List.of(usage));

            send(get("/usages?after=2026-01-01T10:50:00.00Z&before=2026-01-01T11:00:00.00Z")).andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(usage.getId().toString()))
                .andExpect(jsonPath("$[0].applicationId").value(application.getId().toString()))
                .andExpect(jsonPath("$[0].categoryId").value(category.getId().toString()))
                .andExpect(jsonPath("$[0].startTime").value("2026-01-01T10:50:00Z"))
                .andExpect(jsonPath("$[0].endTime").value("2026-01-01T11:00:00Z"));
        }

        @ParameterizedTest
        @ValueSource(strings = {"on=2026-01-01T10:00:00Z&other=1", "on=2026-01-01T10:00:00Z&on=2026-02-01T10:00:00Z"})
        @DisplayName("Expect 200 on unknown query parameters, which are ignored, and repeated ones, whose first value is used")
        void shouldIgnoreUnexpectedParameters(String query) throws Exception {
            when(usageService.getUsage(LOCAL_DAY)).thenReturn(List.of(usage));

            send(get("/usages?" + query)).andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));
        }

        @ParameterizedTest
        @ValueSource(strings = {"", "on=", "on=yesterday", "on=2026-13-01T00:00:00Z", "after=T", "before=T",
            "on=T&after=T", "on=T&after=T&before=T", "after=T&before=abc"})
        @DisplayName("Expect 400 on malformed query parameters")
        void shouldRejectMalformedQuery(String query) throws Exception {
            expectError(send(get("/usages?" + query.replace("=T", "=2026-01-01T00:00:00Z"))), HttpStatus.BAD_REQUEST);
            verifyNoInteractions(usageService);
        }

        @ParameterizedTest
        @CsvSource(delimiter = '|', value = {
            "on     | on=yesterday",
            "on     | on=2026-01-01T10:00:00",
            "on     | on=1767261600000",
            "on     | on=Thu, 01 Jan 2026 10:00:00 GMT",
            "after  | after=abc&before=2026-01-01T00:00:00Z",
            "before | after=2026-01-01T00:00:00Z&before=abc"
        })
        @DisplayName("Expect 400 naming the parameter that is not an ISO-8601 UTC date-time")
        void shouldDescribeInvalidDateTime(String name, String query) throws Exception {
            send(get("/usages?" + query)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value(startsWith("'" + name + "' must be an ISO-8601 UTC date-time")));
        }

        @Test
        @DisplayName("Expect 500 without exposing implementation details on unexpected server-side exceptions")
        void shouldHideUnexpectedExceptionDetails() throws Exception {
            when(usageService.getUsage(LOCAL_DAY)).thenThrow(UNEXPECTED_EXCEPTION);

            expectUnexpectedError(send(get("/usages?on=2026-01-01T10:00:00Z")));
        }
    }

    @Nested
    class CreateUsageTests {
        private static final String BODY = """
            {"application_id": "%s", "category_id": "%s", "startTime": "%s", "endTime": "%s"}""";

        @Test
        @DisplayName("Expect 201 with the id of the created usage")
        void shouldCreateUsage() throws Exception {
            UUID id = UUID.randomUUID();
            when(usageService.addUsage(application, category, START, END)).thenReturn(id);

            expectCreated(send(post("/usages"), createBody(application.getId(), category.getId())), id);
        }

        @Test
        @DisplayName("Expect 400 on an unknown application or a category the application does not have")
        void shouldRejectUnknownIds() throws Exception {
            expectError(send(post("/usages"), createBody(UUID.randomUUID(), category.getId())), HttpStatus.BAD_REQUEST);
            expectError(send(post("/usages"), createBody(application.getId(), UUID.randomUUID())), HttpStatus.BAD_REQUEST);
            verifyNoUsageAdded();
        }

        @Test
        @DisplayName("Expect 400 on a duplicate usage or an end time before the start time")
        void shouldRejectInvalidUsage() throws Exception {
            when(usageService.addUsage(application, category, START, END))
                .thenThrow(new DuplicateUsageException(usage), new UsageDateTimeException());
            String body = createBody(application.getId(), category.getId());

            expectError(send(post("/usages"), body), HttpStatus.BAD_REQUEST);
            expectError(send(post("/usages"), body), HttpStatus.BAD_REQUEST);
        }

        @Test
        @DisplayName("Expect 400 naming every missing field")
        void shouldDescribeMissingFields() throws Exception {
            send(post("/usages"), "{}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("'applicationId' must not be null, 'categoryId' must not be null, "
                    + "'endTime' must not be null, 'startTime' must not be null"));
        }

        @Test
        @DisplayName("Expect 400 on malformed request body")
        void shouldRejectMalformedBody() throws Exception {
            String valid = createBody(application.getId(), category.getId());

            for (String body : List.of(
                "{}",
                valid.replace("application_id", "applicationId"),
                valid.replace("}", ", \"extra\": 1}"),
                valid.replace("\"" + END + "\"", "null"),
                valid.replace("\"" + END + "\"", "1767265200"),
                valid.replace(START.toString(), "2026-01-01")
            ))
                expectError(send(post("/usages"), body), HttpStatus.BAD_REQUEST);
            verifyNoUsageAdded();
        }

        @Test
        @DisplayName("Expect 500 without exposing implementation details on unexpected server-side exceptions")
        void shouldHideUnexpectedExceptionDetails() throws Exception {
            when(usageService.addUsage(any(), any(), any(), any())).thenThrow(UNEXPECTED_EXCEPTION);

            expectUnexpectedError(send(post("/usages"), createBody(application.getId(), category.getId())));
        }

        private String createBody(UUID applicationId, UUID categoryId) {
            return BODY.formatted(applicationId, categoryId, START, END);
        }

        private void verifyNoUsageAdded() {
            verify(usageService, never()).addUsage(any(), any(), any(), any());
        }
    }

    @Nested
    class UpdateUsageTests {
        @ParameterizedTest
        @CsvSource(delimiter = '|', quoteCharacter = '`', value = {
            "{\"startTime\": \"2026-01-01T10:00:00.00Z\"} | 2026-01-01T10:00:00Z | 2026-01-01T11:00:00Z",
            "{\"endTime\": \"2026-01-01T12:00:00.00Z\"}   | 2026-01-01T10:50:00Z | 2026-01-01T12:00:00Z",
            "{}                                           | 2026-01-01T10:50:00Z | 2026-01-01T11:00:00Z"
        })
        @DisplayName("Expect 200 on successful update of the supplied fields")
        void shouldUpdateSuppliedFields(String body, Instant expectedStart, Instant expectedEnd) throws Exception {
            send(patch("/usages/{id}", usage.getId()), body).andExpect(status().isOk());

            verify(usageService).updateUsage(usage, expectedStart, expectedEnd, relationship);
        }

        @Test
        @DisplayName("Expect 400 on a start time that is already used or an end time before the start time")
        void shouldRejectInvalidTimeRange() throws Exception {
            doThrow(new DuplicateUsageException(usage), new UsageDateTimeException())
                .when(usageService).updateUsage(usage, START, END, relationship);

            expectError(send(patch("/usages/{id}", usage.getId()), "{}"), HttpStatus.BAD_REQUEST);
            expectError(send(patch("/usages/{id}", usage.getId()), "{}"), HttpStatus.BAD_REQUEST);
        }

        @ParameterizedTest
        @ValueSource(strings = {"", "[]", "{\"startTime\": null}", "{\"startTime\": \"abc\"}", "{\"endTime\": 1}",
            "{\"application_id\": \"abc\"}"})
        @DisplayName("Expect 400 on malformed request body")
        void shouldRejectMalformedBody(String body) throws Exception {
            expectError(send(patch("/usages/{id}", usage.getId()), body), HttpStatus.BAD_REQUEST);
            verify(usageService, never()).updateUsage(any(), any(), any(), any());
        }

        @ParameterizedTest
        @ValueSource(strings = {"6f1c1c0e-0000-4000-8000-000000000000", "abc"})
        @DisplayName("Expect 404 on a usage that does not exist")
        void shouldReturnNotFound(String id) throws Exception {
            expectError(send(patch("/usages/{id}", id), "{}"), HttpStatus.NOT_FOUND);
        }

        @Test
        @DisplayName("Expect 500 without exposing implementation details on unexpected server-side exceptions")
        void shouldHideUnexpectedExceptionDetails() throws Exception {
            doThrow(UNEXPECTED_EXCEPTION).when(usageService).updateUsage(any(), any(), any(), any());

            expectUnexpectedError(send(patch("/usages/{id}", usage.getId()), "{}"));
        }
    }

    @Nested
    class DeleteUsageTests {
        @Test
        @DisplayName("Expect 200 on successful deletion")
        void shouldDeleteUsage() throws Exception {
            send(delete("/usages/{id}", usage.getId())).andExpect(status().isOk());

            verify(usageService).deleteUsage(usage);
        }

        @ParameterizedTest
        @ValueSource(strings = {"6f1c1c0e-0000-4000-8000-000000000000", "abc"})
        @DisplayName("Expect 404 on a usage that does not exist")
        void shouldReturnNotFound(String id) throws Exception {
            expectError(send(delete("/usages/{id}", id)), HttpStatus.NOT_FOUND);
            verify(usageService, never()).deleteUsage(any());
        }

        @Test
        @DisplayName("Expect 500 without exposing implementation details on unexpected server-side exceptions")
        void shouldHideUnexpectedExceptionDetails() throws Exception {
            doThrow(UNEXPECTED_EXCEPTION).when(usageService).deleteUsage(usage);

            expectUnexpectedError(send(delete("/usages/{id}", usage.getId())));
        }
    }
}

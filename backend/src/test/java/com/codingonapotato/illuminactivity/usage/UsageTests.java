package com.codingonapotato.illuminactivity.usage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import java.time.Instant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import com.codingonapotato.illuminactivity.application.Application;
import com.codingonapotato.illuminactivity.application.ApplicationHasCategory;
import com.codingonapotato.illuminactivity.category.Category;
import com.codingonapotato.illuminactivity.usage.exception.UsageDateTimeException;

public class UsageTests {
    private static final ApplicationHasCategory APPLICATION_CATEGORY =
        new ApplicationHasCategory(
            new Application("C:\\Example\\example.exe", "Example", true),
            new Category("Example", "#FFFFFF"));
    private static final Instant START_TIME = Instant.parse("2026-01-01T10:50:00Z");

    @Test
    @DisplayName("Should create instance with specified fields")
    void testConstructor() {
        Instant endTime = START_TIME.plusSeconds(5 * 60);
        Usage usage = new Usage(APPLICATION_CATEGORY, START_TIME, endTime);

        assertEquals(APPLICATION_CATEGORY, usage.getApplicationCategory());
        assertEquals(START_TIME, usage.getStartTime());
        assertEquals(endTime, usage.getEndTime());
    }

    @Nested
    class ConstructorInputValidationTests {
        @Test
        @DisplayName("should fail when end time is before start time")
        void shouldFailWithEndTimeBeforeStartTime() {
            Instant endTime = START_TIME.minusSeconds(60);

            assertThrows(UsageDateTimeException.class,
                () -> new Usage(APPLICATION_CATEGORY, START_TIME, endTime));
        }
    }

    @Nested
    class SetTimeRangeTests {
        @Test
        @DisplayName("should update end time when it is after start time")
        void shouldSetValidEndTime() {
            Usage usage = new Usage(APPLICATION_CATEGORY, START_TIME, START_TIME);
            Instant endTime = START_TIME.plusSeconds(5 * 60);

            usage.setTimeRange(START_TIME, endTime);

            assertEquals(START_TIME, usage.getStartTime());
            assertEquals(endTime, usage.getEndTime());
        }

        @Test
        @DisplayName("should update start and end time as long as the time range is valid")
        void shouldSetValidTimeRangee() {
            Usage usage = new Usage(APPLICATION_CATEGORY, START_TIME, START_TIME);
            Instant startTime = START_TIME.plusSeconds(60 * 60);
            Instant endTime = startTime.plusSeconds(5 * 60);

            usage.setTimeRange(startTime, endTime);

            assertEquals(startTime, usage.getStartTime());
            assertEquals(endTime, usage.getEndTime());
        }

        @Test
        @DisplayName("should fail when end time is before start time")
        void shouldFailWithEndTimeBeforeStartTime() {
            Usage usage = new Usage(APPLICATION_CATEGORY, START_TIME, START_TIME);
            Instant originalStartTime = usage.getStartTime();
            Instant originalEndTime = usage.getEndTime();
            Instant endTime = START_TIME.minusSeconds(60);

            assertThrows(UsageDateTimeException.class, () -> usage.setTimeRange(START_TIME, endTime));
            assertEquals(originalStartTime, usage.getStartTime());
            assertEquals(originalEndTime, usage.getEndTime());
        }
    }

    @Nested
    class SetApplicationCategoryTests {
        @Test
        @DisplayName("should update the application category")
        void shouldSetApplicationCategory() {
            Usage usage = new Usage(APPLICATION_CATEGORY, START_TIME, START_TIME);
            ApplicationHasCategory replacement = new ApplicationHasCategory(
                new Application("C:\\Example\\other.exe", "Other", true),
                new Category("Replacement", "#000000"));

            usage.setApplicationCategory(replacement);

            assertEquals(replacement, usage.getApplicationCategory());
        }
    }
}

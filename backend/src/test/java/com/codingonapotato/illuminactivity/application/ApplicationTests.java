package com.codingonapotato.illuminactivity.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

public class ApplicationTests {
    private static final String VALID_PATH = "C:\\Program Files\\Example\\example.exe";
    private static final String VALID_PRODUCT_NAME = "Example";

    @Test
    @DisplayName("Should create instance with specified fields")
    void testConstructor() {
        Application application = new Application(VALID_PATH, VALID_PRODUCT_NAME, true);

        assertEquals(VALID_PATH, application.getPath());
        assertEquals(VALID_PRODUCT_NAME, application.getProductName());
        assertEquals(true, application.getTracked());
    }

    @Nested
    class EqualsTests {
        @Test
        @DisplayName("should be equal to a different instance with the same path")
        void shouldEqualInstanceWithSamePath() {
            Application application = new Application(VALID_PATH, VALID_PRODUCT_NAME, true);
            Application samePath = new Application(VALID_PATH, "Other", false);

            assertEquals(application, samePath);
        }

        @Test
        @DisplayName("should not be equal to an instance with a different path")
        void shouldNotEqualInstanceWithDifferentPath() {
            Application application = new Application(VALID_PATH, VALID_PRODUCT_NAME, true);
            Application differentPath = new Application("C:\\Other\\other.exe", VALID_PRODUCT_NAME, true);

            assertNotEquals(application, differentPath);
        }
    }

    @Nested
    class HashCodeTests {
        @Test
        @DisplayName("should have the same hash code as a different instance with the same path")
        void shouldMatchHashCodeOfInstanceWithSamePath() {
            Application application = new Application(VALID_PATH, VALID_PRODUCT_NAME, true);
            Application samePath = new Application(VALID_PATH, "Other", false);

            assertEquals(application.hashCode(), samePath.hashCode());
        }
    }
}

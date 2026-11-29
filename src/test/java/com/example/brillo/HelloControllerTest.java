package com.example.brillo;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class HelloControllerTest {
    @Test
    void convertsDecimalHoursToMinutes() {
        assertEquals(90, HelloController.parseEstimatedMinutes("1.5"));
    }

    @Test
    void acceptsFrenchDecimalSeparator() {
        assertEquals(75, HelloController.parseEstimatedMinutes("1,25"));
    }

    @Test
    void acceptsMinimumAndEstimatesAboveTheFormerLimit() {
        assertEquals(15, HelloController.parseEstimatedMinutes("0,25"));
        assertEquals(600, HelloController.parseEstimatedMinutes("10"));
        assertEquals(7200, HelloController.parseEstimatedMinutes("120"));
    }

    @Test
    void rejectsEstimatesOutsideAllowedRange() {
        assertThrows(IllegalArgumentException.class,
                () -> HelloController.parseEstimatedMinutes("0,24"));
        assertThrows(IllegalArgumentException.class,
                () -> HelloController.parseEstimatedMinutes("100000000"));
    }

    @Test
    void rejectsBlankEstimate() {
        assertThrows(IllegalArgumentException.class,
                () -> HelloController.parseEstimatedMinutes(" "));
    }
}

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
    void acceptsMinimumAndMaximumEstimate() {
        assertEquals(15, HelloController.parseEstimatedMinutes("0,25"));
        assertEquals(480, HelloController.parseEstimatedMinutes("8"));
    }

    @Test
    void rejectsEstimatesOutsideAllowedRange() {
        assertThrows(IllegalArgumentException.class,
                () -> HelloController.parseEstimatedMinutes("0,24"));
        assertThrows(IllegalArgumentException.class,
                () -> HelloController.parseEstimatedMinutes("8,01"));
    }

    @Test
    void rejectsBlankEstimate() {
        assertThrows(IllegalArgumentException.class,
                () -> HelloController.parseEstimatedMinutes(" "));
    }
}
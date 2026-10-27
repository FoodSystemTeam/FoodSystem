package com.kareem.fooddelivery;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class AppSmokeTest {
    @Test
    void mainPrintsLoginAndOnlyOpenRestaurantsWithAvailableMenuItems() {
        PrintStream originalOut = System.out;
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try {
            System.setOut(new PrintStream(output, true, StandardCharsets.UTF_8.name()));

            App.main(new String[0]);
        } catch (java.io.UnsupportedEncodingException e) {
            throw new AssertionError("UTF-8 must be supported by the test runtime", e);
        } finally {
            System.setOut(originalOut);
        }

        String consoleOutput = new String(output.toByteArray(), StandardCharsets.UTF_8);
        assertTrue(consoleOutput.contains("Logged in: Sami Customer (CUSTOMER)"));
        assertTrue(consoleOutput.contains("Bad login -> Invalid username or password"));
        assertTrue(consoleOutput.contains("Open: Nablus Grill"));
        assertTrue(consoleOutput.contains("  - Shawarma 12.50"));
        assertTrue(consoleOutput.contains("  - Falafel Plate 8.00"));
        assertFalse(consoleOutput.contains("Closed Cafe"));
        assertFalse(consoleOutput.contains("Kunafa"));
        assertFalse(consoleOutput.contains("Coffee"));
    }
}

package com.kareem.fooddelivery;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class AppSmokeTest {
    @Test
    void mainDemonstratesOrderBillingSchedulingAndDriverAssignment() {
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
        assertTrue(consoleOutput.contains("StandardOrder (STANDARD) total with fee = 35.26"));
        assertTrue(consoleOutput.contains("ExpressOrder (EXPRESS) total with fee = 40.26"));
        assertTrue(consoleOutput.contains("ScheduledOrder (SCHEDULED) total with fee = 35.26"));
        assertTrue(consoleOutput.contains(
                "scheduled in the past -> InvalidOrderException: Scheduled orders require a future delivery time"));
        assertTrue(consoleOutput.contains("Bicycle 6 km trip allowed? false"));
        assertTrue(consoleOutput.contains("Bicycle 3 km, 2 items allowed? true"));
        assertTrue(consoleOutput.contains("Driver Sara has been assigned to order #4"));
        assertTrue(consoleOutput.contains("8-item order (bicycle excluded) -> ElectricVehicleDriver"));
    }
}

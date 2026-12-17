package com.kareem.fooddelivery.util;

import java.time.LocalDateTime;

/** Production clock based on the system's local time. */
public class SystemTimeProvider implements TimeProvider {
    @Override
    public LocalDateTime now() {
        return LocalDateTime.now();
    }
}

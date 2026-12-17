package com.kareem.fooddelivery.util;

import java.time.LocalDateTime;

/** Supplies the current local time for time-sensitive policies. */
public interface TimeProvider {
    LocalDateTime now();
}

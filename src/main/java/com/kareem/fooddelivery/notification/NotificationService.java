package com.kareem.fooddelivery.notification;

/** Mock this in tests (Mockito) and verify send(...) calls. */
public interface NotificationService {
    void send(Long userId, String message);
}

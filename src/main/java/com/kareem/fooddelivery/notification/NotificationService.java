package com.kareem.fooddelivery.notification;

/** Mock this in tests (Mockito) and verify send(...) calls. */
public interface NotificationService {
    /**
     * Sends a notification to the specified user.
     *
     * @param userId identifier of the recipient
     * @param message notification text
     */
    void send(Long userId, String message);
}

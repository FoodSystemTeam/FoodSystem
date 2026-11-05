package com.kareem.fooddelivery.notification;

public class ConsoleNotificationService implements NotificationService {
    @Override
    public void send(Long userId, String message) {
        System.out.println("  [NOTIFY user#" + userId + "] " + message);
    }
}

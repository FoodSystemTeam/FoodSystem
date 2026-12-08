package com.kareem.fooddelivery.notification;

import com.kareem.fooddelivery.model.Order;
import com.kareem.fooddelivery.model.OrderStatus;
import java.util.Objects;

/** Sends assignment and relevant status messages to the assigned driver. */
public class DriverNotificationObserver implements OrderObserver {
    private final NotificationService notifications;

    public DriverNotificationObserver(NotificationService notifications) {
        this.notifications = Objects.requireNonNull(notifications, "notifications");
    }

    @Override
    public void onOrderEvent(OrderEvent event) {
        Order order = event.getOrder();
        Long driverId = event.getDriver() != null ? event.getDriver().getId() : order.getDriverId();
        if (driverId == null) {
            return;
        }
        String ref = "Order #" + order.getId();
        if (event.getType() == OrderEventType.DRIVER_ASSIGNED) {
            notifications.send(driverId, "You have been assigned to " + ref);
        } else if (event.getType() == OrderEventType.STATUS_CHANGED) {
            if (event.getNewStatus() == OrderStatus.READY) {
                notifications.send(driverId, ref + " is ready for pickup");
            } else if (event.getNewStatus() == OrderStatus.CANCELLED) {
                notifications.send(driverId, ref + " has been cancelled");
            }
        }
    }
}

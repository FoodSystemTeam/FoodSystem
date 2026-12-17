package com.kareem.fooddelivery.notification;

import com.kareem.fooddelivery.model.Order;
import com.kareem.fooddelivery.model.OrderStatus;
import java.util.Objects;

/** Sends the existing customer-facing lifecycle messages. */
public class CustomerNotificationObserver implements OrderObserver {
    private final NotificationService notifications;

    public CustomerNotificationObserver(NotificationService notifications) {
        this.notifications = Objects.requireNonNull(notifications, "notifications");
    }

    @Override
    public void onOrderEvent(OrderEvent event) {
        Order order = event.getOrder();
        if (event.getType() == OrderEventType.DRIVER_ASSIGNED && event.getDriver() != null) {
            notifications.send(order.getCustomerId(), "Driver " + event.getDriver().getName()
                    + " has been assigned to order #" + order.getId());
        } else if (event.getType() == OrderEventType.STATUS_CHANGED) {
            OrderStatus status = event.getNewStatus();
            String ref = "Order #" + order.getId();
            String message = status == OrderStatus.OUT_FOR_DELIVERY ? ref + " is out for delivery"
                    : status == OrderStatus.DELIVERED ? ref + " has been delivered"
                    : ref + " status changed to " + status;
            notifications.send(order.getCustomerId(), message);
        }
    }
}

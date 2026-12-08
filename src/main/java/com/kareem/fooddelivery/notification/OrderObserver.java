package com.kareem.fooddelivery.notification;

/** Receives persisted order lifecycle events. */
public interface OrderObserver {
    void onOrderEvent(OrderEvent event);
}

package com.kareem.fooddelivery.ui;

public interface AppNavigator {
    void showRestaurants();
    void showMenu(Long restaurantId);
    void showCheckout();
    void showOrderStatus(Long orderId);
    void showOrders();

    default void showCustomerOrders() { showOrders(); }
    default void showManagerOrders() { showOrders(); }
    default void showAllOrders() { showOrders(); }

    void refreshNavigation();
}
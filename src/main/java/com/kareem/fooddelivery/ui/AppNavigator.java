package com.kareem.fooddelivery.ui;

/** Navigation actions exposed by the application dashboard views. */
public interface AppNavigator {
    /** Displays the restaurant catalog. */
    void showRestaurants();
    /**
     * Displays a restaurant's menu.
     *
     * @param restaurantId identifier of the restaurant
     */
    void showMenu(Long restaurantId);
    /** Displays the checkout view. */
    void showCheckout();
    /**
     * Displays order status details.
     *
     * @param orderId identifier of the order
     */
    void showOrderStatus(Long orderId);
    /** Displays the order list appropriate to the current workspace. */
    void showOrders();

    /** Displays customer orders; the default implementation delegates to {@link #showOrders()}. */
    default void showCustomerOrders() { showOrders(); }
    /** Displays manager orders; the default implementation delegates to {@link #showOrders()}. */
    default void showManagerOrders() { showOrders(); }
    /** Displays all orders; the default implementation delegates to {@link #showOrders()}. */
    default void showAllOrders() { showOrders(); }

    /** Refreshes navigation controls to reflect the current view state. */
    void refreshNavigation();
}
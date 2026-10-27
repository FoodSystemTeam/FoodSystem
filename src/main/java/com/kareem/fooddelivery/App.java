package com.kareem.fooddelivery;

import com.kareem.fooddelivery.config.DataSeeder;
import com.kareem.fooddelivery.model.MenuItem;
import com.kareem.fooddelivery.model.Restaurant;
import com.kareem.fooddelivery.model.User;
import com.kareem.fooddelivery.repository.*;
import com.kareem.fooddelivery.service.AuthService;
import com.kareem.fooddelivery.service.MenuService;
import com.kareem.fooddelivery.service.RestaurantService;

/** Manual smoke test (Sprint 1). Run as Java Application. */
public class App {
    public static void main(String[] args) {
        UserRepository users = new InMemoryUserRepository();
        RestaurantRepository restaurants = new InMemoryRestaurantRepository();
        MenuItemRepository menu = new InMemoryMenuItemRepository();
        DataSeeder.seed(users, restaurants, menu);

        AuthService auth = new AuthService(users);
        RestaurantService restaurantService = new RestaurantService(restaurants);
        MenuService menuService = new MenuService(menu, restaurants);

        User u = auth.login("customer1", "pass123");
        System.out.println("Logged in: " + u.getFullName() + " (" + u.getRole() + ")");
        try {
            auth.login("customer1", "wrong");
        } catch (RuntimeException e) {
            System.out.println("Bad login -> " + e.getMessage());
        }

        for (Restaurant r : restaurantService.getOpenRestaurants()) {
            System.out.println("Open: " + r.getName());
            for (MenuItem m : menuService.getAvailableMenu(r.getId())) {
                System.out.println("  - " + m.getName() + " " + m.getPrice());
            }
        }
    }
}

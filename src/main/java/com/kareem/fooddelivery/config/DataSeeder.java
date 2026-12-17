package com.kareem.fooddelivery.config;

import com.kareem.fooddelivery.model.BicycleDriver;
import com.kareem.fooddelivery.model.CarDriver;
import com.kareem.fooddelivery.model.Driver;
import com.kareem.fooddelivery.model.DriverStatus;
import com.kareem.fooddelivery.model.ElectricVehicleDriver;
import com.kareem.fooddelivery.model.MenuItem;
import com.kareem.fooddelivery.model.MotorcycleDriver;
import com.kareem.fooddelivery.model.Restaurant;
import com.kareem.fooddelivery.model.Role;
import com.kareem.fooddelivery.model.User;
import com.kareem.fooddelivery.repository.DriverRepository;
import com.kareem.fooddelivery.repository.MenuItemRepository;
import com.kareem.fooddelivery.repository.RestaurantRepository;
import com.kareem.fooddelivery.repository.UserRepository;
import com.kareem.fooddelivery.util.PasswordHasher;
import java.math.BigDecimal;

/** Demo data so the app runs without a database. Teammates can reuse it in tests. */
public final class DataSeeder {
    private DataSeeder() { }

    public static void seed(UserRepository users, RestaurantRepository restaurants, MenuItemRepository menu) {
        users.save(new User("customer1", PasswordHasher.sha256("pass123"), "Sami Customer", Role.CUSTOMER));
        User manager = users.save(new User("manager1", PasswordHasher.sha256("admin123"),
                "Mona Manager", Role.MANAGER));

        Restaurant grill = restaurants.save(new Restaurant("Nablus Grill", true,
                32.2211, 35.2544, 5.0, new BigDecimal("20.00"), manager.getId()));
        Restaurant cafe = restaurants.save(new Restaurant("Closed Cafe", false,
                32.2250, 35.2600, 5.0, new BigDecimal("10.00")));

        menu.save(new MenuItem(grill.getId(), "Shawarma", new BigDecimal("12.50"), true));
        menu.save(new MenuItem(grill.getId(), "Falafel Plate", new BigDecimal("8.00"), true));
        menu.save(new MenuItem(grill.getId(), "Kunafa", new BigDecimal("15.00"), false));
        menu.save(new MenuItem(cafe.getId(), "Coffee", new BigDecimal("4.00"), true));
    }

    public static void seedDrivers(DriverRepository drivers) {
        drivers.save(new BicycleDriver("Ahmad", 32.2215, 35.2548));
        drivers.save(new MotorcycleDriver("Layla", 32.2301, 35.2544));
        Driver busyCar = new CarDriver("Omar", 32.2212, 35.2545);
        busyCar.setStatus(DriverStatus.BUSY);
        drivers.save(busyCar);
        drivers.save(new ElectricVehicleDriver("Sara", 32.2260, 35.2600, 3.0));
    }
}

package com.kareem.fooddelivery;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.kareem.fooddelivery.config.DataSeeder;
import com.kareem.fooddelivery.exception.AuthenticationException;
import com.kareem.fooddelivery.model.MenuItem;
import com.kareem.fooddelivery.model.Restaurant;
import com.kareem.fooddelivery.model.Role;
import com.kareem.fooddelivery.model.User;
import com.kareem.fooddelivery.repository.InMemoryMenuItemRepository;
import com.kareem.fooddelivery.repository.InMemoryRestaurantRepository;
import com.kareem.fooddelivery.repository.InMemoryUserRepository;
import com.kareem.fooddelivery.service.AuthService;
import com.kareem.fooddelivery.service.MenuService;
import com.kareem.fooddelivery.service.RestaurantService;
import com.kareem.fooddelivery.util.PasswordHasher;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class Sprint1IntegrationTest {
    private InMemoryUserRepository userRepository;
    private InMemoryRestaurantRepository restaurantRepository;
    private InMemoryMenuItemRepository menuItemRepository;
    private AuthService authService;
    private RestaurantService restaurantService;
    private MenuService menuService;

    @BeforeEach
    void setUp() {
        userRepository = new InMemoryUserRepository();
        restaurantRepository = new InMemoryRestaurantRepository();
        menuItemRepository = new InMemoryMenuItemRepository();
        authService = new AuthService(userRepository);
        restaurantService = new RestaurantService(restaurantRepository);
        menuService = new MenuService(menuItemRepository, restaurantRepository);
    }

    @Test
    void seededDataSupportsSprintOneAuthenticationRestaurantAndMenuFlows() {
        DataSeeder.seed(userRepository, restaurantRepository, menuItemRepository);

        User customer = authService.login("customer1", "pass123");
        User manager = authService.login("manager1", "admin123");
        assertEquals(Role.CUSTOMER, customer.getRole());
        assertEquals("Sami Customer", customer.getFullName());
        assertEquals(Role.MANAGER, manager.getRole());
        assertEquals("Mona Manager", manager.getFullName());

        AuthenticationException invalidPassword = assertThrows(AuthenticationException.class,
                () -> authService.login("customer1", "wrong"));
        assertEquals("Invalid username or password", invalidPassword.getMessage());
        AuthenticationException missingUser = assertThrows(AuthenticationException.class,
                () -> authService.login("unknown", "pass123"));
        assertEquals("Invalid username or password", missingUser.getMessage());

        assertEquals(2, userRepository.findAll().size());

        List<Restaurant> openRestaurants = restaurantService.getOpenRestaurants();
        assertEquals(1, openRestaurants.size());
        Restaurant grill = openRestaurants.get(0);
        assertNotNull(grill.getId());
        assertEquals("Nablus Grill", grill.getName());
        assertTrue(grill.isOpen());

        Restaurant closedCafe = restaurantRepository.findById(2L).orElseThrow(
                () -> new AssertionError("Seeded closed restaurant was not stored"));
        assertEquals("Closed Cafe", closedCafe.getName());
        assertFalse(closedCafe.isOpen());
        assertFalse(openRestaurants.contains(closedCafe));

        List<MenuItem> grillMenu = menuService.getAvailableMenu(grill.getId());
        assertEquals(2, grillMenu.size());
        assertEquals(Arrays.asList("Shawarma", "Falafel Plate"), Arrays.asList(
                grillMenu.get(0).getName(), grillMenu.get(1).getName()));
        assertEquals(Arrays.asList(new BigDecimal("12.50"), new BigDecimal("8.00")),
                Arrays.asList(grillMenu.get(0).getPrice(), grillMenu.get(1).getPrice()));
        for (MenuItem item : grillMenu) {
            assertNotNull(item.getId());
            assertEquals(grill.getId(), item.getRestaurantId());
            assertTrue(item.isAvailable());
        }

        List<MenuItem> allGrillItems = menuItemRepository.findByRestaurantId(grill.getId());
        assertEquals(3, allGrillItems.size());
        assertTrue(allGrillItems.stream().anyMatch(item ->
                item.getName().equals("Kunafa")
                        && !item.isAvailable()
                        && item.getPrice().compareTo(new BigDecimal("15.00")) == 0));
        assertEquals(4, menuItemRepository.findAll().size());
    }

    @Test
    void inMemoryRepositoriesPersistAndFindRealSprintOneEntities() {
        User user = new User("integration-user", PasswordHasher.sha256("integration-password"),
                "Integration User", Role.CUSTOMER);
        User savedUser = userRepository.save(user);
        assertEquals(1L, savedUser.getId());
        assertTrue(userRepository.findById(savedUser.getId()).isPresent());
        assertTrue(userRepository.findByUsername("integration-user").isPresent());
        assertEquals(1, userRepository.findAll().size());

        Restaurant restaurant = new Restaurant("Repository Restaurant", true, 0.0, 0.0, 2.0,
                new BigDecimal("0.00"));
        Restaurant savedRestaurant = restaurantRepository.save(restaurant);
        assertEquals(1L, savedRestaurant.getId());
        assertTrue(restaurantRepository.findById(savedRestaurant.getId()).isPresent());
        assertEquals(1, restaurantRepository.findAll().size());
        assertFalse(restaurantRepository.findById(99L).isPresent());

        MenuItem matchingItem = new MenuItem(savedRestaurant.getId(), "Matching", new BigDecimal("0.01"),
                true);
        MenuItem otherRestaurantItem = new MenuItem(99L, "Other", new BigDecimal("99.99"), false);
        MenuItem savedMatchingItem = menuItemRepository.save(matchingItem);
        menuItemRepository.save(otherRestaurantItem);

        assertEquals(1L, savedMatchingItem.getId());
        assertEquals(2, menuItemRepository.findAll().size());
        List<MenuItem> forRestaurant = menuItemRepository.findByRestaurantId(savedRestaurant.getId());
        assertEquals(1, forRestaurant.size());
        assertEquals("Matching", forRestaurant.get(0).getName());
        assertEquals(savedRestaurant.getId(), forRestaurant.get(0).getRestaurantId());
        assertTrue(forRestaurant.get(0).isAvailable());
        assertEquals(0, new BigDecimal("0.01").compareTo(forRestaurant.get(0).getPrice()));
    }
}

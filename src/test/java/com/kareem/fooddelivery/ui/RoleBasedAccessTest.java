package com.kareem.fooddelivery.ui;

import com.kareem.fooddelivery.exception.AuthorizationException;
import com.kareem.fooddelivery.model.Role;
import com.kareem.fooddelivery.model.User;
import com.kareem.fooddelivery.service.AuthService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RoleBasedAccessTest {

    @BeforeEach
    void clear() {
        AppContext.INSTANCE.clearSession();
    }

    @AfterEach
    void cleanup() {
        AppContext.INSTANCE.clearSession();
    }

    @Test
    void customerLoginHasCustomerRole() {
        User user = AppContext.INSTANCE.auth.login("customer1", "pass123");
        assertEquals(Role.CUSTOMER, user.getRole());
    }

    @Test
    void managerLoginHasManagerRole() {
        User user = AppContext.INSTANCE.auth.login("manager1", "admin123");
        assertEquals(Role.MANAGER, user.getRole());
    }

    @Test
    void roleGuardCustomerAllowsCustomer() {
        AppContext.INSTANCE.currentUser = AppContext.INSTANCE.auth.login("customer1", "pass123");
        RoleGuard.requireCustomer();
        assertTrue(RoleGuard.hasRole(Role.CUSTOMER));
    }

    @Test
    void roleGuardCustomerRejectsManager() {
        AppContext.INSTANCE.currentUser = AppContext.INSTANCE.auth.login("manager1", "admin123");
        assertThrows(AuthorizationException.class, RoleGuard::requireCustomer);
    }

    @Test
    void roleGuardCustomerRejectsUnauthenticated() {
        assertThrows(AuthorizationException.class, RoleGuard::requireCustomer);
    }

    @Test
    void roleGuardManagerAllowsManager() {
        AppContext.INSTANCE.currentUser = AppContext.INSTANCE.auth.login("manager1", "admin123");
        RoleGuard.requireManager();
        assertTrue(RoleGuard.hasRole(Role.MANAGER));
    }

    @Test
    void roleGuardManagerRejectsCustomer() {
        AppContext.INSTANCE.currentUser = AppContext.INSTANCE.auth.login("customer1", "pass123");
        assertThrows(AuthorizationException.class, RoleGuard::requireManager);
    }

    @Test
    void clearSessionRemovesState() {
        AppContext.INSTANCE.currentUser = AppContext.INSTANCE.auth.login("customer1", "pass123");
        AppContext.INSTANCE.basket.add(new com.kareem.fooddelivery.dto.OrderItemRequest(1L, 2));
        AppContext.INSTANCE.selectedRestaurantId = 1L;
        AppContext.INSTANCE.currentOrderId = 5L;
        AppContext.INSTANCE.clearSession();
        org.junit.jupiter.api.Assertions.assertNull(AppContext.INSTANCE.currentUser);
        assertTrue(AppContext.INSTANCE.basket.isEmpty());
        org.junit.jupiter.api.Assertions.assertNull(AppContext.INSTANCE.selectedRestaurantId);
        org.junit.jupiter.api.Assertions.assertNull(AppContext.INSTANCE.currentOrderId);
    }

    @Test
    void switchingAccountsDoesNotLeakBasket() {
        AppContext.INSTANCE.currentUser = AppContext.INSTANCE.auth.login("customer1", "pass123");
        AppContext.INSTANCE.basket.add(new com.kareem.fooddelivery.dto.OrderItemRequest(1L, 2));
        AppContext.INSTANCE.clearSession();
        AppContext.INSTANCE.currentUser = AppContext.INSTANCE.auth.login("manager1", "admin123");
        assertTrue(AppContext.INSTANCE.basket.isEmpty());
        assertEquals(Role.MANAGER, AppContext.INSTANCE.currentUser.getRole());
    }
}
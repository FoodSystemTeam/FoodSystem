package com.kareem.fooddelivery.ui;

import com.kareem.fooddelivery.exception.AuthorizationException;
import com.kareem.fooddelivery.model.Role;
import com.kareem.fooddelivery.model.User;

public final class RoleGuard {
    private RoleGuard() { }

    public static User currentUser() {
        return AppContext.INSTANCE.currentUser;
    }

    public static boolean hasRole(Role role) {
        User user = currentUser();
        return user != null && user.getRole() == role;
    }

    public static void require(Role role) {
        User user = currentUser();
        if (user == null) {
            throw new AuthorizationException("Authentication required");
        }
        if (user.getRole() != role) {
            throw new AuthorizationException("Access denied: " + role + " role required");
        }
    }

    public static void requireCustomer() {
        require(Role.CUSTOMER);
    }

    public static void requireManager() {
        require(Role.MANAGER);
    }
}
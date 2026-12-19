package com.kareem.fooddelivery.ui;

import com.kareem.fooddelivery.exception.AuthorizationException;
import com.kareem.fooddelivery.model.Role;
import com.kareem.fooddelivery.model.User;

/** Provides access checks for authenticated users and application roles. */
public final class RoleGuard {
    private RoleGuard() { }

    /** Returns the current user.
     * @return current user, or {@code null} when no user is signed in
     */
    public static User currentUser() {
        return AppContext.INSTANCE.currentUser;
    }

    /**
     * Checks whether the current user has the specified role.
     *
     * @param role role to check
     * @return {@code true} if a signed-in user has the role
     */
    public static boolean hasRole(Role role) {
        User user = currentUser();
        return user != null && user.getRole() == role;
    }

    /**
     * Requires an authenticated user with the specified role.
     *
     * @param role required role
     * @throws AuthorizationException if no user is signed in or the user has a different role
     */
    public static void require(Role role) {
        User user = currentUser();
        if (user == null) {
            throw new AuthorizationException("Authentication required");
        }
        if (user.getRole() != role) {
            throw new AuthorizationException("Access denied: " + role + " role required");
        }
    }

    /**
     * Requires an authenticated customer.
     *
     * @throws AuthorizationException if no customer is signed in
     */
    public static void requireCustomer() {
        require(Role.CUSTOMER);
    }

    /**
     * Requires an authenticated manager.
     *
     * @throws AuthorizationException if no manager is signed in
     */
    public static void requireManager() {
        require(Role.MANAGER);
    }
}
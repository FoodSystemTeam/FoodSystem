package com.kareem.fooddelivery.repository;

import com.kareem.fooddelivery.model.User;
import java.util.Optional;

/** Persistence operations specific to user accounts. */
public interface UserRepository extends Repository<User> {
    /**
     * Looks up a user by username.
     *
     * @param username account username
     * @return matching user, or an empty optional when none exists
     */
    Optional<User> findByUsername(String username);
}

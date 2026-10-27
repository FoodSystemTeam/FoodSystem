package com.kareem.fooddelivery.repository;

import com.kareem.fooddelivery.model.User;
import java.util.Optional;

public class InMemoryUserRepository extends InMemoryRepository<User> implements UserRepository {
    @Override
    public Optional<User> findByUsername(String username) {
        return store.values().stream()
                .filter(u -> u.getUsername().equals(username))
                .findFirst();
    }
}

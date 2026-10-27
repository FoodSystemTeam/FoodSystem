package com.kareem.fooddelivery.repository;

import com.kareem.fooddelivery.model.User;
import java.util.Optional;

public interface UserRepository extends Repository<User> {
    Optional<User> findByUsername(String username);
}

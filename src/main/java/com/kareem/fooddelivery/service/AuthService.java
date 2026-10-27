package com.kareem.fooddelivery.service;

import com.kareem.fooddelivery.exception.AuthenticationException;
import com.kareem.fooddelivery.model.User;
import com.kareem.fooddelivery.repository.UserRepository;
import com.kareem.fooddelivery.util.PasswordHasher;

/** US1.1 - Customer/Manager login. */
public class AuthService {
    static final String INVALID_MSG = "Invalid username or password";

    private final UserRepository userRepository;

    public AuthService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public User login(String username, String password) {
        if (username == null || username.trim().isEmpty() || password == null || password.isEmpty()) {
            throw new AuthenticationException(INVALID_MSG);
        }
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new AuthenticationException(INVALID_MSG));
        if (!user.getPasswordHash().equals(PasswordHasher.sha256(password))) {
            throw new AuthenticationException(INVALID_MSG);
        }
        return user;
    }
}

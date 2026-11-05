package com.kareem.fooddelivery.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.kareem.fooddelivery.exception.AuthenticationException;
import com.kareem.fooddelivery.model.Role;
import com.kareem.fooddelivery.model.User;
import com.kareem.fooddelivery.repository.UserRepository;
import com.kareem.fooddelivery.util.PasswordHasher;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {
    private static final String INVALID_MESSAGE = "Invalid username or password";

    @Mock
    private UserRepository userRepository;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(userRepository);
    }

    @ParameterizedTest
    @EnumSource(Role.class)
    void login_returnsMatchingUserForCustomerAndManager(Role role) {
        String username = role == Role.CUSTOMER ? "customer1" : "manager1";
        String password = role == Role.CUSTOMER ? "customer-password" : "manager-password";
        User expected = new User(username, PasswordHasher.sha256(password), "Test User", role);
        when(userRepository.findByUsername(username)).thenReturn(Optional.of(expected));

        User actual = authService.login(username, password);

        assertSame(expected, actual);
        assertEquals(role, actual.getRole());
        verify(userRepository).findByUsername(username);
    }

    @Test
    void login_rejectsIncorrectPasswordWithGenericAuthenticationError() {
        User user = new User("customer1", PasswordHasher.sha256("correct-password"),
                "Test Customer", Role.CUSTOMER);
        when(userRepository.findByUsername("customer1")).thenReturn(Optional.of(user));

        AuthenticationException exception = assertThrows(AuthenticationException.class,
                () -> authService.login("customer1", "incorrect-password"));

        assertEquals(INVALID_MESSAGE, exception.getMessage());
        verify(userRepository).findByUsername("customer1");
    }

    @Test
    void login_rejectsNonexistentUsernameWithGenericAuthenticationError() {
        when(userRepository.findByUsername("missing-user")).thenReturn(Optional.empty());

        AuthenticationException exception = assertThrows(AuthenticationException.class,
                () -> authService.login("missing-user", "some-password"));

        assertEquals(INVALID_MESSAGE, exception.getMessage());
        verify(userRepository).findByUsername("missing-user");
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", " ", "\t\n"})
    void login_rejectsNullOrBlankUsernameWithoutQueryingRepository(String username) {
        AuthenticationException exception = assertThrows(AuthenticationException.class,
                () -> authService.login(username, "some-password"));

        assertEquals(INVALID_MESSAGE, exception.getMessage());
        verifyNoInteractions(userRepository);
    }

    @ParameterizedTest
    @NullAndEmptySource
    void login_rejectsNullOrEmptyPasswordWithoutQueryingRepository(String password) {
        AuthenticationException exception = assertThrows(AuthenticationException.class,
                () -> authService.login("customer1", password));

        assertEquals(INVALID_MESSAGE, exception.getMessage());
        verifyNoInteractions(userRepository);
    }

    @ParameterizedTest
    @ValueSource(strings = {" ", " secret "})
    void login_hashesNonemptyPasswordExactlyAsProvided(String password) {
        User expected = new User("customer1", PasswordHasher.sha256(password),
                "Test Customer", Role.CUSTOMER);
        when(userRepository.findByUsername("customer1")).thenReturn(Optional.of(expected));

        User actual = authService.login("customer1", password);

        assertSame(expected, actual);
        verify(userRepository).findByUsername("customer1");
    }

    @Test
    void login_passesNonblankUsernameToRepositoryWithoutTrimming() {
        String username = " customer1 ";
        User expected = new User(username, PasswordHasher.sha256("password"),
                "Test Customer", Role.CUSTOMER);
        when(userRepository.findByUsername(username)).thenReturn(Optional.of(expected));

        User actual = authService.login(username, "password");

        assertSame(expected, actual);
        verify(userRepository).findByUsername(username);
    }
}

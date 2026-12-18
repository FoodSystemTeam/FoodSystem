package com.kareem.fooddelivery;

import static org.junit.jupiter.api.Assertions.*;

import com.kareem.fooddelivery.dto.OrderItemRequest;
import com.kareem.fooddelivery.model.Address;
import com.kareem.fooddelivery.model.Role;
import com.kareem.fooddelivery.ui.AppContext;
import com.kareem.fooddelivery.ui.FoodDeliveryApp;
import com.kareem.fooddelivery.ui.I18n;
import javafx.scene.control.Button;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.testfx.framework.junit5.ApplicationTest;

class LoginTest extends ApplicationTest {
    private Stage stage;

    @Override
    public void start(Stage stage) {
        this.stage = stage;
        I18n.setLanguage(I18n.Language.EN);
        AppContext.INSTANCE.clearSession();
        new FoodDeliveryApp().start(stage);
    }

    @AfterEach
    void cleanup() {
        interact(() -> AppContext.INSTANCE.clearSession());
    }

    @Test
    void failedAuthenticationClearsPreviousSession() {
        interact(() -> {
            seedStaleSession();
            openLoginView();
            enter("nobody", "wrong");
            lookup(".signin-btn").queryAs(Button.class).fire();
            assertNull(AppContext.INSTANCE.currentUser);
            assertSessionCleared();
        });
    }

    @Test
    void customerCredentialsAreRejectedInManagerWorkspace() {
        interact(() -> {
            openLoginView();
            AppContext.INSTANCE.basket.add(new OrderItemRequest(1L, 1));
            AppContext.INSTANCE.selectedRestaurantId = 1L;
            AppContext.INSTANCE.currentOrderId = 99L;
            lookup(I18n.t("login.workspace.manager")).queryAs(Button.class).fire();
            enter("customer1", "pass123");
            lookup(".signin-btn").queryAs(Button.class).fire();
            assertNull(AppContext.INSTANCE.currentUser);
            assertTrue(AppContext.INSTANCE.basket.isEmpty());
            assertNull(AppContext.INSTANCE.selectedRestaurantId);
            assertNull(AppContext.INSTANCE.currentOrderId);
        });
    }

    @Test
    void managerCredentialsAreRejectedInCustomerWorkspace() {
        interact(() -> {
            seedStaleSession();
            openLoginView();
            enter("manager1", "admin123");
            lookup(".signin-btn").queryAs(Button.class).fire();
            assertNull(AppContext.INSTANCE.currentUser);
            assertSessionCleared();
        });
    }

    @Test
    void successfulCustomerLoginSetsCustomerSession() {
        interact(() -> {
            openLoginView();
            enter("customer1", "pass123");
            lookup(".signin-btn").queryAs(Button.class).fire();
            assertEquals(Role.CUSTOMER, AppContext.INSTANCE.currentUser.getRole());
        });
    }

    @Test
    void successfulManagerLoginSetsManagerSession() {
        interact(() -> {
            openLoginView();
            lookup(I18n.t("login.workspace.manager")).queryAs(Button.class).fire();
            enter("manager1", "admin123");
            lookup(".signin-btn").queryAs(Button.class).fire();
            assertEquals(Role.MANAGER, AppContext.INSTANCE.currentUser.getRole());
        });
    }

    @Test
    void failedLoginClearsBasketAddressOrderAndRestaurant() {
        interact(() -> {
            AppContext.INSTANCE.basket.add(new OrderItemRequest(1L, 1));
            AppContext.INSTANCE.selectedRestaurantId = 1L;
            AppContext.INSTANCE.currentOrderId = 99L;
            openLoginView();
            enter("nobody", "wrong");
            lookup(".signin-btn").queryAs(Button.class).fire();
            assertTrue(AppContext.INSTANCE.basket.isEmpty());
            assertNull(AppContext.INSTANCE.selectedRestaurantId);
            assertNull(AppContext.INSTANCE.currentOrderId);
            assertNull(AppContext.INSTANCE.deliveryAddress);
        });
    }

    private void openLoginView() {
        lookup(".primary-button").queryAs(Button.class).fire();
        stage.getScene().getRoot().applyCss();
        stage.getScene().getRoot().layout();
    }

    private void enter(String email, String password) {
        TextField emailField = lookup(".input-email").nth(0).queryAs(TextField.class);
        PasswordField passwordField = lookup(".input-email").nth(1).queryAs(PasswordField.class);
        emailField.setText(email);
        passwordField.setText(password);
    }

    private void seedStaleSession() {
        AppContext.INSTANCE.currentUser =
                AppContext.INSTANCE.auth.login("customer1", "pass123");
        AppContext.INSTANCE.basket.add(new OrderItemRequest(1L, 1));
        AppContext.INSTANCE.selectedRestaurantId = 1L;
        AppContext.INSTANCE.currentOrderId = 99L;
        AppContext.INSTANCE.deliveryAddress =
                new Address("Old Street", "Old City", 31.0, 35.0);
    }

    private void assertSessionCleared() {
        assertTrue(AppContext.INSTANCE.basket.isEmpty());
        assertNull(AppContext.INSTANCE.selectedRestaurantId);
        assertNull(AppContext.INSTANCE.currentOrderId);
        assertNull(AppContext.INSTANCE.deliveryAddress);
    }
}

package com.kareem.fooddelivery.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.kareem.fooddelivery.model.Role;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.testfx.framework.junit5.ApplicationTest;

class LoginViewFxTest extends ApplicationTest {
    @Override
    public void start(Stage stage) {
        I18n.setLanguage(I18n.Language.EN);
        AppContext.INSTANCE.clearSession();
        new FoodDeliveryApp().start(stage);
    }

    @AfterEach
    void cleanupSessionAndLanguage() {
        interact(() -> {
            AppContext.INSTANCE.clearSession();
            I18n.setLanguage(I18n.Language.EN);
        });
    }

    @Test
    void loginFormRendersControlsAndWorkspaceButtons() {
        openLoginView();

        interact(() -> {
            TextField email =
                    lookup(".input-email").nth(0).queryAs(TextField.class);
            PasswordField password =
                    lookup(".input-email").nth(1).queryAs(PasswordField.class);
            Button signIn = lookup(".signin-btn").queryAs(Button.class);

            assertNotNull(email);
            assertNotNull(password);
            assertEquals(I18n.t("login.button.customer"), signIn.getText());
            assertEquals(2, lookup(".workspace-btn").queryAll().size());
        });
    }

    @Test
    void invalidLoginDisplaysVisibleErrorFeedback() {
        openLoginView();

        interact(() -> {
            TextField email =
                    lookup(".input-email").nth(0).queryAs(TextField.class);
            PasswordField password =
                    lookup(".input-email").nth(1).queryAs(PasswordField.class);
            email.clear();
            email.setText("nobody");
            password.clear();
            password.setText("wrong");
            lookup(".signin-btn").queryAs(Button.class).fire();

            Label error = lookup(".error-label").queryAs(Label.class);
            assertEquals(I18n.t("login.error"), error.getText());
            assertTrue(error.isManaged());
            assertTrue(error.isVisible());
            assertEquals(null, AppContext.INSTANCE.currentUser);
        });
    }

    @Test
    void successfulCustomerLoginRoutesToCustomerView() {
        openLoginView();

        interact(() -> {
            TextField email =
                    lookup(".input-email").nth(0).queryAs(TextField.class);
            PasswordField password =
                    lookup(".input-email").nth(1).queryAs(PasswordField.class);
            email.clear();
            email.setText("customer1");
            password.clear();
            password.setText("pass123");
            lookup(".signin-btn").queryAs(Button.class).fire();

            assertEquals(Role.CUSTOMER,
                    AppContext.INSTANCE.currentUser.getRole());
            assertNotNull(lookup(".main-root").query());
        });
    }

    private void openLoginView() {
        interact(() -> lookup(".primary-button").queryAs(Button.class).fire());
    }
}

package com.kareem.fooddelivery.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.testfx.framework.junit5.ApplicationTest;
import org.testfx.util.WaitForAsyncUtils;

class RestaurantCatalogMenuFxTest extends ApplicationTest {
    private Stage stage;

    @Override
    public void start(Stage stage) {
        this.stage = stage;
        I18n.setLanguage(I18n.Language.EN);
        AppContext.INSTANCE.clearSession();
        AppContext.INSTANCE.currentUser =
                AppContext.INSTANCE.auth.login("customer1", "pass123");

        Scene scene = new Scene(new MainView().getRoot(), 1100, 700);
        this.stage.setScene(scene);
        this.stage.show();
    }

    @BeforeEach
    void resetCustomerView() {
        I18n.setLanguage(I18n.Language.EN);
        AppContext.INSTANCE.clearSession();
        AppContext.INSTANCE.currentUser =
                AppContext.INSTANCE.auth.login("customer1", "pass123");
        Platform.runLater(() -> this.stage.getScene().setRoot(
                new MainView().getRoot()));
        WaitForAsyncUtils.waitForFxEvents();
    }

    @AfterEach
    void resetSession() {
        AppContext.INSTANCE.clearSession();
        I18n.setLanguage(I18n.Language.EN);
    }

    @Test
    void restaurantCatalogRendersOpenSeededRestaurant() {
        assertTrue(lookup("Nablus Grill").tryQuery().isPresent());
        assertFalse(lookup("Closed Cafe").tryQuery().isPresent());
    }

    @Test
    void restaurantSearchFiltersRenderedCards() {
        TextField search = lookup(".search-field").queryAs(TextField.class);
        Platform.runLater(() -> {
            search.clear();
            search.setText("Nablus");
        });
        WaitForAsyncUtils.waitForFxEvents();

        assertEquals("Nablus", search.getText());
        assertTrue(lookup("Nablus Grill").tryQuery().isPresent());

        Platform.runLater(() -> {
            search.clear();
            search.setText("no matching restaurant");
        });
        WaitForAsyncUtils.waitForFxEvents();

        assertTrue(lookup(I18n.t("restaurants.empty")).tryQuery().isPresent());
    }

    @Test
    void selectingRestaurantNavigatesToItsMenu() {
        press(I18n.t("restaurant.viewMenu"));

        assertTrue(lookup("Nablus Grill").tryQuery().isPresent());
        assertTrue(lookup("Shawarma").tryQuery().isPresent());
        assertFalse(lookup("Kunafa").tryQuery().isPresent());
    }

    @Test
    void quantitySelectorIncrementsAndDecrementsWithinBounds() {
        interact(() -> {
            stage.getScene().setRoot(new QuantitySelector(1, 5, 1));
            Label quantity = lookup(".quantity-value").nth(0).queryAs(Label.class);
            assertEquals("1", quantity.getText());

            Button plus = lookup(".quantity-plus").queryAs(Button.class);
            plus.fire();
            plus.fire();
            assertEquals("3", quantity.getText());

            lookup(".quantity-minus").queryAs(Button.class).fire();
            assertEquals("2", quantity.getText());
        });
    }

    @Test
    void addingMenuItemUpdatesBasketWithSelectedQuantity() {
        press(I18n.t("restaurant.viewMenu"));

        press(".quantity-plus");
        press(".quantity-plus");
        press(I18n.t("menu.add"));

        assertEquals(1, AppContext.INSTANCE.basket.size());
        assertEquals(3, AppContext.INSTANCE.basket.get(0).getQuantity());
    }

    @Test
    void basketNavigationPreservesBasketWhenOpeningCheckout() {
        press(I18n.t("restaurant.viewMenu"));
        press(I18n.t("menu.add"));
        press(I18n.t("basket.checkout"));

        assertTrue(lookup(I18n.t("checkout.heading")).tryQuery().isPresent());
        assertEquals(1, AppContext.INSTANCE.basket.size());
    }

    private void press(String selector) {
        interact(() -> lookup(selector).queryAs(Button.class).fire());
    }
}

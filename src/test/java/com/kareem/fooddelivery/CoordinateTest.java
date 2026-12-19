package com.kareem.fooddelivery;

import static org.junit.jupiter.api.Assertions.*;

import com.kareem.fooddelivery.dto.OrderItemRequest;
import com.kareem.fooddelivery.model.Address;
import com.kareem.fooddelivery.model.MenuItem;
import com.kareem.fooddelivery.repository.InMemoryRepository;
import com.kareem.fooddelivery.ui.AppContext;
import com.kareem.fooddelivery.ui.CheckoutPane;
import com.kareem.fooddelivery.ui.I18n;
import java.lang.reflect.Field;
import java.util.Map;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.testfx.framework.junit5.ApplicationTest;

class CoordinateTest extends ApplicationTest {
    private final AppContext context = AppContext.INSTANCE;
    private CheckoutPane pane;
    private Stage stage;
    private I18n.Language previousLanguage;
    private Long createdOrderId;

    @Override
    public void start(Stage stage) {
        this.stage = stage;
        previousLanguage = I18n.current();
        I18n.setLanguage(I18n.Language.EN);
        pane = null;
        seedCoordinate();
        pane = new CheckoutPane(Mockito.mock(com.kareem.fooddelivery.ui.AppNavigator.class));
        stage.setScene(new Scene(pane, 800, 900));
        stage.show();
    }

    @BeforeEach
    void resetBeforeTest() {
        interact(() -> {
            createdOrderId = null;
            context.clearSession();
            seedCoordinate();
        });
    }

    private void seedCoordinate() {
        context.clearSession();
        context.currentUser = context.auth.login("customer1", "pass123");
        MenuItem item = context.menu.findAll().stream()
                .filter(menuItem -> menuItem.getName().equals("Shawarma"))
                .findFirst().orElseThrow();
        context.selectedRestaurantId = item.getRestaurantId();
        context.basket.add(new OrderItemRequest(item.getId(), 2));
    }

    @AfterEach
    void cleanup() {
        interact(() -> {
            try {
                if (createdOrderId != null) {
                    context.payments.findByOrderId(createdOrderId).forEach(payment ->
                            removeRecord(context.payments, payment.getId()));
                    removeRecord(context.orders, createdOrderId);
                }
            } finally {
                context.clearSession();
                I18n.setLanguage(previousLanguage);
            }
        });
    }

    @Test
    void validCustomerCoordinatesArePersistedInAddressAndOrder() {
        interact(() -> {
            fillAddress("32.2211", "35.2544");
            press("location.select");
            assertEquals(32.2211, context.deliveryAddress.getLatitude(), 0.0001);
            assertEquals(35.2544, context.deliveryAddress.getLongitude(), 0.0001);
            assertFalse(context.basket.isEmpty(), "Basket must be populated before checkout");
            press("order.place");
            assertNotNull(context.currentOrderId, "Checkout did not persist an order. Visible labels: " + labelTexts());
            createdOrderId = context.currentOrderId;
            assertEquals(context.deliveryAddress,
                    context.orders.findById(context.currentOrderId).orElseThrow().getDeliveryAddress());
        });
    }

    @Test
    void invalidLatitudeIsRejected() {
        interact(() -> {
            fillAddress("91", "35");
            press("location.select");
            assertLabel(I18n.t("error.generic") + ": " + I18n.t("address.invalidLat"));
        });
    }

    @Test
    void latitudeBelowMinimumIsRejected() {
        interact(() -> fillAddressAndAssert("-91", "35", "address.invalidLat"));
    }

    @Test
    void invalidLongitudeIsRejected() {
        interact(() -> {
            fillAddress("32", "-181");
            press("location.select");
            assertLabel(I18n.t("error.generic") + ": " + I18n.t("address.invalidLon"));
        });
    }

    @Test
    void longitudeAboveMaximumIsRejected() {
        interact(() -> fillAddressAndAssert("32", "181", "address.invalidLon"));
    }

    @Test
    void missingLatitudeIsRejected() {
        interact(() -> fillAddressAndAssert("", "35", "address.invalidCoords"));
    }

    @Test
    void missingLongitudeIsRejected() {
        interact(() -> fillAddressAndAssert("32", "", "address.invalidCoords"));
    }

    @Test
    void nonnumericCoordinatesAreRejected() {
        interact(() -> fillAddressAndAssert("abc", "35", "address.invalidCoords"));
    }

    @Test
    void nanAndInfinityAreRejected() {
        interact(() -> fillAddressAndAssert("NaN", "Infinity", "address.invalidCoords"));
    }

    @Test
    void infiniteLongitudeIsRejectedWhenLatitudeIsFinite() {
        interact(() -> fillAddressAndAssert("32", "Infinity", "address.invalidCoords"));
    }

    @Test
    void savedDeliveryCoordinatesArePrefilledInCheckout() {
        interact(() -> {
            context.deliveryAddress =
                    new Address("Old Street", "Nablus", 32.2211, 35.2544);
            pane = new CheckoutPane(Mockito.mock(
                    com.kareem.fooddelivery.ui.AppNavigator.class));
            stage.setScene(new Scene(pane, 800, 900));

            assertEquals("32.2211", field("address.lat").getText());
            assertEquals("35.2544", field("address.lon").getText());
        });
    }

    @Test
    void restaurantCoordinatesAreNotSubstituted() {
        interact(() -> {
            double restaurantLat = context.restaurantService
                    .getById(context.selectedRestaurantId).getLatitude();
            double restaurantLon = context.restaurantService
                    .getById(context.selectedRestaurantId).getLongitude();
            fillAddress("40.7128", "-74.0060");
            press("location.select");
            Address address = context.deliveryAddress;
            assertNotNull(address);
            assertNotEquals(restaurantLat, address.getLatitude());
            assertNotEquals(restaurantLon, address.getLongitude());
        });
    }

    private void fillAddressAndAssert(String lat, String lon, String key) {
        fillAddress(lat, lon);
        press("location.select");
        assertLabel(I18n.t("error.generic") + ": " + I18n.t(key));
    }

    private void fillAddress(String lat, String lon) {
        field("address.city").setText("Nablus");
        field("address.street").setText("Main Street");
        field("address.contact").setText("0591234567");
        field("address.lat").setText(lat);
        field("address.lon").setText(lon);
    }

    private TextField field(String key) {
        return pane.getChildren().stream().filter(TextField.class::isInstance)
                .map(TextField.class::cast)
                .filter(input -> I18n.t(key).equals(input.getPromptText()))
                .findFirst().orElseThrow();
    }

    private void press(String key) {
        lookup(I18n.t(key)).queryAs(Button.class).fire();
    }

    private void assertLabel(String text) {
        Label label = lookup(text).queryAs(Label.class);
        assertTrue(label.isVisible() && label.isManaged(), text);
    }

    private String labelTexts() {
        java.util.List<String> texts = new java.util.ArrayList<>();
        collectLabelTexts(pane, texts);
        return texts.toString();
    }

    private void collectLabelTexts(javafx.scene.Parent parent, java.util.List<String> texts) {
        for (javafx.scene.Node node : parent.getChildrenUnmodifiable()) {
            if (node instanceof Label label && label.getText() != null) {
                texts.add(label.getText());
            }
            if (node instanceof javafx.scene.Parent child) {
                collectLabelTexts(child, texts);
            }
        }
    }

    private static void removeRecord(Object repository, Long id) {
        try {
            Field store = InMemoryRepository.class.getDeclaredField("store");
            store.setAccessible(true);
            ((Map<?, ?>) store.get(repository)).remove(id);
        } catch (ReflectiveOperationException ex) {
            throw new AssertionError(ex);
        }
    }
}

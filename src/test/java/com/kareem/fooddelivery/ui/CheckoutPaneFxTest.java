package com.kareem.fooddelivery.ui;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

import com.kareem.fooddelivery.dto.OrderItemRequest;
import com.kareem.fooddelivery.model.MenuItem;
import com.kareem.fooddelivery.repository.InMemoryRepository;
import java.lang.reflect.Field;
import java.util.Map;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.testfx.framework.junit5.ApplicationTest;

class CheckoutPaneFxTest extends ApplicationTest {
    private final AppContext context = AppContext.INSTANCE;
    private I18n.Language previousLanguage;
    private CheckoutPane pane;

    @Override
    public void start(Stage stage) {
        previousLanguage = I18n.current();
        I18n.setLanguage(I18n.Language.EN);
        context.clearSession();
        context.currentUser = context.auth.login("customer1", "pass123");
        MenuItem item = context.menu.findAll().stream()
                .filter(entry -> entry.getName().equals("Shawarma"))
                .findFirst().orElseThrow();
        context.selectedRestaurantId = item.getRestaurantId();
        context.basket.add(new OrderItemRequest(item.getId(), 2));
        pane = new CheckoutPane(mock(AppNavigator.class));
        stage.setScene(new Scene(pane, 800, 900));
        stage.show();
    }

    @AfterEach
    void resetCheckout() {
        interact(() -> {
            try {
                Long id = context.currentOrderId;
                if (id != null) {
                    context.payments.findByOrderId(id).forEach(payment ->
                            removeRecord(context.payments, payment.getId()));
                    removeRecord(context.orders, id);
                }
            } finally {
                context.clearSession();
                I18n.setLanguage(previousLanguage);
            }
        });
    }

    // The singleton repositories expose no delete operation. Remove only this order's data.
    private static void removeRecord(Object repository, Long id) {
        try {
            Field store = InMemoryRepository.class.getDeclaredField("store");
            store.setAccessible(true);
            ((Map<?, ?>) store.get(repository)).remove(id);
        } catch (ReflectiveOperationException ex) {
            throw new AssertionError(ex);
        }
    }

    @Test
    void summaryUpdatesWhenQuantityChangesAndLastItemIsRemoved() {
        interact(() -> {
            assertLabel(I18n.t("checkout.heading"));
            assertLabel(I18n.t("checkout.summary"));
            assertLabel("Shawarma  \u00d7  2");
            assertLabel("25.00  (2)");
            lookup(".quantity-plus").queryAs(Button.class).fire();
            assertLabel("37.50  (3)");
            press("cart.remove");
            assertLabel(I18n.t("basket.empty"));
            assertLabel("0.00  (0)");
            assertTrue(context.basket.isEmpty());
        });
    }

    @Test
    void missingAddressAndInvalidContactPreventCheckout() {
        interact(() -> {
            press("order.place");
            assertLabel(I18n.t("error.generic") + ": " + I18n.t("address.invalid"));
            fillAddress("bad-phone");
            press("order.place");
            assertLabel(I18n.t("error.generic") + ": " + I18n.t("address.contactInvalid"));
            assertNull(context.currentOrderId);
            assertEquals(1, context.basket.size());
            assertTrue(lookup(I18n.t("payment.payCash")).tryQuery().isEmpty());
        });
    }

    @Test
    void insufficientCashShowsAmountDueAndLeavesOrderUnpaid() {
        interact(() -> {
            placeOrder();
            field("payment.amount").setText("1.00");
            press("payment.payCash");
            assertLabel(I18n.t("payment.failed") + ": Invalid cash amount. Amount due: 27.00");
            assertFalse(context.paymentService.isPaid(context.currentOrderId));
        });
    }

    @Test
    void billIncludesDeliveryAndPrefilledCashPaysTheOrder() {
        interact(() -> {
            placeOrder();
            assertLabel(I18n.t("bill.delivery"));
            assertLabel("2.00");
            assertLabel(I18n.t("bill.total"));
            assertLabel("27.00");
            assertEquals("27.00", field("payment.amount").getText());
            press("payment.payCash");
            assertLabel(I18n.t("payment.success") + " (PAID)");
            assertTrue(context.paymentService.isPaid(context.currentOrderId));
        });
    }

    private void placeOrder() {
        fillAddress("0591234567");
        press("location.select");
        assertLabel(I18n.t("location.updated"));
        press("order.place");
        assertNotNull(context.currentOrderId);
        assertTrue(context.basket.isEmpty());
        assertLabel(I18n.t("payment.heading"));
    }

    private void fillAddress(String contact) {
        field("address.city").setText("Nablus");
        field("address.street").setText("Main Street");
        field("address.contact").setText(contact);
        field("address.lat").setText("32.2211");
        field("address.lon").setText("35.2544");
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
}

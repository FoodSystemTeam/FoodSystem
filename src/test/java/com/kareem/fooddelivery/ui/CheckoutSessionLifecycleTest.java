package com.kareem.fooddelivery.ui;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doCallRealMethod;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import com.kareem.fooddelivery.dto.OrderItemRequest;
import com.kareem.fooddelivery.model.MenuItem;
import com.kareem.fooddelivery.repository.InMemoryRepository;
import com.kareem.fooddelivery.service.BillingService;
import java.lang.reflect.Field;
import java.util.Map;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.testfx.framework.junit5.ApplicationTest;

class CheckoutSessionLifecycleTest extends ApplicationTest {
    private final AppContext context = AppContext.INSTANCE;
    private Stage stage;
    private MainView mainView;
    private I18n.Language previousLanguage;
    private BillingService originalBilling;
    private Long createdOrderId;

    @Override
    public void start(Stage stage) {
        this.stage = stage;
        previousLanguage = I18n.current();
        originalBilling = context.billing;
        I18n.setLanguage(I18n.Language.EN);
        seedCheckout();
        mainView = new MainView();
        stage.setScene(new Scene(mainView.getRoot(), 1100, 800));
        stage.show();
        mainView.showCheckout();
        layoutCurrentScene();
    }

    @BeforeEach
    void resetCheckout() {
        interact(() -> {
            setFinalField(context, "billing", originalBilling);
            createdOrderId = null;
            seedCheckout();
            mainView.showCheckout();
            layoutCurrentScene();
        });
    }

    @AfterEach
    void cleanCheckout() {
        interact(() -> {
            try {
                Long orderId = createdOrderId != null ? createdOrderId : context.currentOrderId;
                if (orderId != null) {
                    context.payments.findByOrderId(orderId).forEach(payment ->
                            removeRecord(context.payments, payment.getId()));
                    removeRecord(context.orders, orderId);
                }
            } finally {
                setFinalField(context, "billing", originalBilling);
                context.clearSession();
                I18n.setLanguage(previousLanguage);
            }
        });
    }

    @Test
    void billedOrderAndPaymentFormAreRestoredWithoutRepeatingBilling() {
        interact(() -> {
            BillingService billing = spy(originalBilling);
            setFinalField(context, "billing", billing);
            int orderCount = context.orders.findAll().size();
            Long orderId = placeOrder();
            String total = context.checkoutSession.getBill().getFinalTotal().toPlainString();

            mainView.showRestaurants();
            mainView.showCheckout();
            layoutCurrentScene();

            assertEquals(orderId, context.checkoutSession.getOrderId());
            assertEquals(total, field("payment.amount").getText());
            assertLabel(I18n.t("payment.heading"));
            assertEquals(orderCount + 1, context.orders.findAll().size());
            verify(billing, times(1)).calculateBill(orderId);

            MenuItem item = context.menu.findAll().stream()
                    .filter(entry -> entry.getName().equals("Shawarma"))
                    .findFirst().orElseThrow();
            context.basket.add(new OrderItemRequest(item.getId(), 1));
            press("order.place");

            assertEquals(orderId, context.checkoutSession.getOrderId());
            assertEquals(orderCount + 1, context.orders.findAll().size());
            assertEquals(1, context.basket.size());
            verify(billing, times(1)).calculateBill(orderId);
            assertLabel(I18n.t("order.retry"));
        });
    }

    @Test
    void failedBillingCanBeRetriedAfterLeavingAndReturningToCheckout() {
        interact(() -> {
            BillingService billing = spy(originalBilling);
            doThrow(new IllegalStateException("Billing unavailable"))
                    .doCallRealMethod()
                    .when(billing).calculateBill(anyLong());
            setFinalField(context, "billing", billing);
            int orderCount = context.orders.findAll().size();

            Long orderId = placeOrder();
            assertNull(context.checkoutSession.getBill());
            assertEquals(1, context.basket.size());
            assertEquals(orderCount + 1, context.orders.findAll().size());

            mainView.showRestaurants();
            mainView.showCheckout();
            layoutCurrentScene();
            assertLabel(I18n.t("billing.pending"));
            press("order.place");

            assertEquals(orderId, context.checkoutSession.getOrderId());
            assertNotNull(context.checkoutSession.getBill());
            assertEquals(orderCount + 1, context.orders.findAll().size());
            assertTrue(context.basket.isEmpty());
            assertLabel(I18n.t("payment.heading"));
            verify(billing, times(2)).calculateBill(orderId);
        });
    }

    @Test
    void successfulPaymentClearsCheckoutStateAndCannotBeSubmittedTwice() {
        interact(() -> {
            int orderCount = context.orders.findAll().size();
            Long orderId = placeOrder();
            press("payment.payCash");

            assertTrue(context.paymentService.isPaid(orderId));
            assertNull(context.checkoutSession.getOrderId());
            assertNull(context.checkoutSession.getBill());
            assertEquals(1, context.paymentService.getPayments(orderId).size());

            press("payment.paid");
            assertEquals(1, context.paymentService.getPayments(orderId).size());

            mainView.showRestaurants();
            mainView.showCheckout();
            layoutCurrentScene();

            assertFalse(context.checkoutSession.hasActiveOrder());
            assertFalse(hasLabel(I18n.t("payment.heading")));
            assertTrue(context.basket.isEmpty());
            assertEquals(orderCount + 1, context.orders.findAll().size());
            press("order.place");
            assertEquals(orderCount + 1, context.orders.findAll().size());
        });
    }

    @Test
    void clearingTheUserSessionDiscardsCheckoutRecoveryState() {
        interact(() -> {
            Long orderId = placeOrder();
            assertNotNull(context.checkoutSession.getBill());

            context.clearSession();

            assertFalse(context.checkoutSession.hasActiveOrder());
            assertNull(context.checkoutSession.getOrderId());
            assertNull(context.checkoutSession.getBill());
            assertNull(context.currentOrderId);
            assertTrue(context.orders.findById(orderId).isPresent());
        });
    }

    private Long placeOrder() {
        fillAddress();
        press("location.select");
        press("order.place");
        assertNotNull(context.currentOrderId);
        createdOrderId = context.currentOrderId;
        return createdOrderId;
    }

    private void fillAddress() {
        field("address.city").setText("Nablus");
        field("address.street").setText("Main Street");
        field("address.contact").setText("0591234567");
        field("address.lat").setText("32.2211");
        field("address.lon").setText("35.2544");
    }

    private TextField field(String key) {
        return checkoutPane().getChildren().stream()
                .filter(TextField.class::isInstance)
                .map(TextField.class::cast)
                .filter(input -> I18n.t(key).equals(input.getPromptText()))
                .findFirst().orElseThrow();
    }

    private void press(String key) {
        checkoutPane().getChildren().stream()
                .filter(Button.class::isInstance)
                .map(Button.class::cast)
                .filter(button -> I18n.t(key).equals(button.getText()))
                .findFirst().orElseThrow().fire();
    }

    private void assertLabel(String text) {
        Label label = checkoutPane().getChildren().stream()
                .filter(Label.class::isInstance)
                .map(Label.class::cast)
                .filter(candidate -> candidate.getText().contains(text))
                .findFirst().orElseThrow();
        assertTrue(label.isVisible() && label.isManaged(), text);
    }

    private boolean hasLabel(String text) {
        return checkoutPane().getChildren().stream()
                .filter(Label.class::isInstance)
                .map(Label.class::cast)
                .anyMatch(candidate -> candidate.getText().contains(text));
    }

    private CheckoutPane checkoutPane() {
        ScrollPane scrollPane = (ScrollPane) mainView.getRoot().getCenter();
        VBox content = (VBox) scrollPane.getContent();
        return (CheckoutPane) content.getChildren().get(0);
    }

    private void seedCheckout() {
        context.clearSession();
        context.currentUser = context.auth.login("customer1", "pass123");
        MenuItem item = context.menu.findAll().stream()
                .filter(entry -> entry.getName().equals("Shawarma"))
                .findFirst().orElseThrow();
        context.selectedRestaurantId = item.getRestaurantId();
        context.basket.add(new OrderItemRequest(item.getId(), 2));
    }

    private void layoutCurrentScene() {
        stage.getScene().getRoot().applyCss();
        stage.getScene().getRoot().layout();
    }

    private static void setFinalField(Object target, String name, Object value) {
        try {
            Field field = AppContext.class.getDeclaredField(name);
            field.setAccessible(true);
            field.set(target, value);
        } catch (ReflectiveOperationException ex) {
            throw new AssertionError(ex);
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

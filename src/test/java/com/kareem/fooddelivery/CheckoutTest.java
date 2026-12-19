package com.kareem.fooddelivery;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doCallRealMethod;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import com.kareem.fooddelivery.dto.OrderItemRequest;
import com.kareem.fooddelivery.model.Address;
import com.kareem.fooddelivery.model.MenuItem;
import com.kareem.fooddelivery.model.Order;
import com.kareem.fooddelivery.repository.InMemoryRepository;
import com.kareem.fooddelivery.service.BillingService;
import com.kareem.fooddelivery.service.OrderService;
import com.kareem.fooddelivery.ui.AppContext;
import com.kareem.fooddelivery.ui.AppNavigator;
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

class CheckoutTest extends ApplicationTest {
    private final AppContext context = AppContext.INSTANCE;
    private I18n.Language previousLanguage;
    private CheckoutPane pane;
    private BillingService originalBilling;
    private OrderService originalOrderService;
    private AppNavigator navigator;

    @Override
    public void start(Stage stage) {
        previousLanguage = I18n.current();
        I18n.setLanguage(I18n.Language.EN);
        originalBilling = context.billing;
        originalOrderService = context.orderService;
        navigator = Mockito.mock(AppNavigator.class);
        pane = null;
        seedCheckout();
        pane = new CheckoutPane(navigator);
        stage.setScene(new Scene(pane, 800, 900));
        stage.show();
    }

    @BeforeEach
    void resetBeforeTest() {
        interact(() -> {
            setFinalField(context, "billing", originalBilling);
            setFinalField(context, "orderService", originalOrderService);
            Mockito.reset(navigator);
            context.clearSession();
            seedCheckout();
        });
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

    @AfterEach
    void cleanup() {
        interact(() -> {
            setFinalField(context, "billing", originalBilling);
            setFinalField(context, "orderService", originalOrderService);
            Long id = context.currentOrderId;
            if (id != null) {
                context.payments.findByOrderId(id).forEach(payment ->
                        removeRecord(context.payments, payment.getId()));
                removeRecord(context.orders, id);
            }
            context.clearSession();
            I18n.setLanguage(previousLanguage);
        });
    }

    @Test
    void testPlaceOrderCalledBeforeOrderCreated() {
        interact(() -> {
            fillAddress("0591234567", "32.2211", "35.2544");
            press("location.select");
            press("order.place");

            assertNotNull(context.currentOrderId);
            Order persisted = context.orders.findById(context.currentOrderId).orElseThrow();
            assertNotNull(persisted.getId());
            assertEquals(context.currentUser.getId(), persisted.getCustomerId());
        });
    }

    @Test
    void testPersistedOrderIdNotNull() {
        interact(() -> {
            fillAddress("0591234567", "32.2211", "35.2544");
            press("location.select");
            press("order.place");

            assertNotNull(context.currentOrderId);
            assertNotNull(context.orders.findById(context.currentOrderId).orElseThrow().getId());
        });
    }

    @Test
    void testBillingFailurePreservesOrderId() {
        interact(() -> {
            BillingService failingBilling = spy(originalBilling);
            doThrow(new IllegalStateException("Billing unavailable"))
                    .doCallRealMethod()
                    .when(failingBilling).calculateBill(anyLong());
            setFinalField(context, "billing", failingBilling);

            fillAddress("0591234567", "32.2211", "35.2544");
            press("location.select");
            press("order.place");

            assertNotNull(context.currentOrderId);
            assertTrue(context.orders.findById(context.currentOrderId).isPresent());
            assertTrue(context.basket.isEmpty());
            assertOrderItems(context.currentOrderId);
            assertLabel(I18n.t("billing.pending"));
        });
    }

    @Test
    void testOrderItemsRemainAvailableForRetryWhenBillingFails() {
        interact(() -> {
            BillingService failingBilling = spy(originalBilling);
            doThrow(new IllegalStateException("Billing unavailable"))
                    .doCallRealMethod()
                    .when(failingBilling).calculateBill(anyLong());
            setFinalField(context, "billing", failingBilling);

            fillAddress("0591234567", "32.2211", "35.2544");
            press("location.select");
            press("order.place");

            assertTrue(context.basket.isEmpty());
            assertOrderItems(context.currentOrderId);
            assertNotNull(context.currentOrderId);
        });
    }

    @Test
    void testBasketClearedAfterSuccessfulCheckoutAndRetry() {
        interact(() -> {
            BillingService failingBilling = spy(originalBilling);
            doThrow(new IllegalStateException("Billing unavailable"))
                    .doCallRealMethod()
                    .when(failingBilling).calculateBill(anyLong());
            setFinalField(context, "billing", failingBilling);

            fillAddress("0591234567", "32.2211", "35.2544");
            press("location.select");
            press("order.place");
            Long originalOrderId = context.currentOrderId;
            int orderCount = context.orders.findAll().size();
            assertTrue(context.basket.isEmpty());

            press("order.place");

            assertEquals(originalOrderId, context.currentOrderId);
            assertEquals(orderCount, context.orders.findAll().size());
            assertTrue(context.basket.isEmpty());
            assertLabel(I18n.t("payment.heading"));
        });
    }

    @Test
    void testDuplicateOrderBlockedByState() {
        interact(() -> {
            fillAddress("0591234567", "32.2211", "35.2544");
            press("location.select");
            press("order.place");
            Long orderId = context.currentOrderId;
            int orderCount = context.orders.findAll().size();

            MenuItem item = context.menu.findAll().stream()
                    .filter(entry -> entry.getName().equals("Shawarma"))
                    .findFirst().orElseThrow();
            context.basket.add(new OrderItemRequest(item.getId(), 2));
            press("order.place");

            assertEquals(orderId, context.currentOrderId);
            assertEquals(orderCount, context.orders.findAll().size());
            assertEquals(1, context.basket.size());
            assertLabel(I18n.t("order.retry"));
        });
    }

    @Test
    void persistedOrderIsNotDuplicatedWhenNavigationRefreshFails() {
        interact(() -> {
            BillingService billing = spy(originalBilling);
            setFinalField(context, "billing", billing);
            Mockito.doThrow(new IllegalStateException("Navigation unavailable"))
                    .when(navigator).refreshNavigation();
            fillAddress("0591234567", "32.2211", "35.2544");
            press("location.select");
            int orderCount = context.orders.findAll().size();

            press("order.place");

            Long orderId = context.currentOrderId;
            assertNotNull(orderId);
            assertEquals(orderCount + 1, context.orders.findAll().size());
            assertTrue(context.basket.isEmpty());
            assertLabel("Navigation unavailable");

            press("order.place");

            assertEquals(orderId, context.currentOrderId);
            assertEquals(orderCount + 1, context.orders.findAll().size());
            assertNotNull(context.orders.findById(orderId).orElseThrow().getBill());
            assertTrue(context.basket.isEmpty());
            assertLabel(I18n.t("payment.heading"));
            verify(billing, times(1)).calculateBill(orderId);
        });
    }

    @Test
    void nullOrderServiceResultShowsErrorAndPreservesBasket() {
        interact(() -> {
            stubOrderServiceResult(null);
            assertOrderCreationFailurePreservesBasket();
        });
    }

    @Test
    void orderWithoutPersistedIdShowsErrorAndPreservesBasket() {
        interact(() -> {
            Order orderWithoutId = Mockito.mock(Order.class);
            Mockito.when(orderWithoutId.getId()).thenReturn(null);
            stubOrderServiceResult(orderWithoutId);
            assertOrderCreationFailurePreservesBasket();
        });
    }

    @Test
    void testDuplicatePaymentBlocked() {
        interact(() -> {
            fillAddress("0591234567", "32.2211", "35.2544");
            press("location.select");
            press("order.place");
            field("payment.amount").setText(context.orders.findById(context.currentOrderId)
                    .orElseThrow().getBill().getFinalTotal().toPlainString());
            press("payment.payCash");
            int paidCount = context.paymentService.getPayments(context.currentOrderId).size();

            lookup(I18n.t("payment.paid")).queryAs(Button.class).fire();

            assertEquals(paidCount, context.paymentService.getPayments(context.currentOrderId).size());
            assertTrue(context.paymentService.isPaid(context.currentOrderId));
        });
    }

    private void stubOrderServiceResult(Order result) {
        OrderService orderService = spy(originalOrderService);
        Mockito.doReturn(result).when(orderService).placeOrder(
                Mockito.anyLong(), Mockito.anyLong(), Mockito.anyList(),
                Mockito.any(Address.class));
        setFinalField(context, "orderService", orderService);
    }

    private void assertOrderCreationFailurePreservesBasket() {
        int orderCount = context.orders.findAll().size();
        fillAddress("0591234567", "32.2211", "35.2544");
        press("location.select");
        press("order.place");

        assertNull(context.currentOrderId);
        assertEquals(orderCount, context.orders.findAll().size());
        assertEquals(1, context.basket.size());
        assertLabel(I18n.t("order.creation.failed"));
    }

    private void assertOrderItems(Long orderId) {
        Order persisted = context.orders.findById(orderId).orElseThrow();
        assertEquals(1, persisted.getItems().size());
        assertEquals("Shawarma", persisted.getItems().get(0).getName());
        assertEquals(2, persisted.getItems().get(0).getQuantity());
    }

    private void fillAddress(String contact, String lat, String lon) {
        field("address.city").setText("Nablus");
        field("address.street").setText("Main Street");
        field("address.contact").setText(contact);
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

    private void assertLabel(String textFragment) {
        boolean found = containsLabelText(pane, textFragment);
        assertTrue(found, "Missing label containing: " + textFragment);
    }

    private boolean containsLabelText(javafx.scene.Parent parent, String textFragment) {
        for (javafx.scene.Node node : parent.getChildrenUnmodifiable()) {
            if (node instanceof Label label
                    && label.getText() != null
                    && label.getText().contains(textFragment)) {
                return true;
            }
            if (node instanceof javafx.scene.Parent child) {
                if (containsLabelText(child, textFragment)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static void setFinalField(Object target, String fieldName, Object value) {
        try {
            Field field = target.getClass().getDeclaredField(fieldName);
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

package com.kareem.fooddelivery.ui;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doCallRealMethod;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import com.kareem.fooddelivery.dto.OrderItemRequest;
import com.kareem.fooddelivery.exception.InvalidPaymentException;
import com.kareem.fooddelivery.model.Bill;
import com.kareem.fooddelivery.model.MenuItem;
import com.kareem.fooddelivery.model.Order;
import com.kareem.fooddelivery.model.OrderStatus;
import com.kareem.fooddelivery.model.Restaurant;
import com.kareem.fooddelivery.model.Role;
import com.kareem.fooddelivery.model.User;
import com.kareem.fooddelivery.repository.InMemoryRepository;
import com.kareem.fooddelivery.repository.OrderRepository;
import com.kareem.fooddelivery.service.BillingService;
import com.kareem.fooddelivery.service.DeliveryFeeCalculator;
import com.kareem.fooddelivery.service.OrderService;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import javafx.scene.Node;
import javafx.scene.Parent;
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
    private final OrderService originalOrderService = context.orderService;
    private final List<Long> createdOrderIds = new ArrayList<>();
    private Long testRestaurantId;
    private Long testMenuItemId;
    private Long replacementUserId;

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
            setFinalField(context, "orderService", originalOrderService);
            createdOrderIds.clear();
            testRestaurantId = null;
            testMenuItemId = null;
            replacementUserId = null;
            seedCheckout();
            mainView.showCheckout();
            layoutCurrentScene();
        });
    }

    @AfterEach
    void cleanCheckout() {
        interact(() -> {
            try {
                for (Long orderId : createdOrderIds) {
                    context.payments.findByOrderId(orderId).forEach(payment ->
                            removeRecord(context.payments, payment.getId()));
                    removeRecord(context.orders, orderId);
                }
                if (testMenuItemId != null) {
                    removeRecord(context.menu, testMenuItemId);
                }
                if (testRestaurantId != null) {
                    removeRecord(context.restaurants, testRestaurantId);
                }
                if (replacementUserId != null) {
                    removeRecord(context.users, replacementUserId);
                }
            } finally {
                setFinalField(context, "billing", originalBilling);
                setFinalField(context, "orderService", originalOrderService);
                context.clearSession();
                I18n.setLanguage(previousLanguage);
            }
        });
    }

    @Test
    void sameRestaurantBasketSurvivesNavigationWhileBilledOrderIsRestored() {
        interact(() -> {
            BillingService billing = spy(originalBilling);
            setFinalField(context, "billing", billing);
            int orderCount = context.orders.findAll().size();
            Long orderId = placeOrder();
            String total = context.orders.findById(orderId).orElseThrow()
                    .getBill().getFinalTotal().toPlainString();

            addMenuItemFromRestaurant("Nablus Grill", "Falafel Plate");
            navigateToCheckout();
            layoutCurrentScene();

            assertEquals(orderId, context.checkoutSession.getOrderId());
            assertEquals(total, field("payment.amount").getText());
            assertLabel(I18n.t("payment.heading"));
            assertEquals(orderCount + 1, context.orders.findAll().size());
            verify(billing, times(1)).calculateBill(orderId);

            MenuItem pendingItem = context.menu.findAll().stream()
                    .filter(entry -> entry.getName().equals("Falafel Plate"))
                    .findFirst().orElseThrow();
            assertBasketContains(pendingItem.getId(), 1);
            assertOrderContainsOnly(orderId, "Shawarma", 2);
            press("order.place");

            assertEquals(orderId, context.checkoutSession.getOrderId());
            assertEquals(orderCount + 1, context.orders.findAll().size());
            assertBasketContains(pendingItem.getId(), 1);
            assertOrderContainsOnly(orderId, "Shawarma", 2);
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
            assertNull(context.orders.findById(orderId).orElseThrow().getBill());
            assertTrue(context.basket.isEmpty());
            assertEquals(orderCount + 1, context.orders.findAll().size());

            addMenuItemFromRestaurant("Nablus Grill", "Falafel Plate");
            navigateToCheckout();
            layoutCurrentScene();
            assertLabel(I18n.t("billing.pending"));
            press("order.place");

            assertEquals(orderId, context.checkoutSession.getOrderId());
            assertNotNull(context.orders.findById(orderId).orElseThrow().getBill());
            assertEquals(orderCount + 1, context.orders.findAll().size());
            MenuItem pendingItem = context.menu.findAll().stream()
                    .filter(entry -> entry.getName().equals("Falafel Plate"))
                    .findFirst().orElseThrow();
            assertBasketContains(pendingItem.getId(), 1);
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
            assertNotNull(context.orders.findById(orderId).orElseThrow().getBill());

            context.clearSession();

            assertFalse(context.checkoutSession.hasActiveOrder());
            assertNull(context.checkoutSession.getOrderId());
            assertNull(context.currentOrderId);
            assertTrue(context.orders.findById(orderId).isPresent());
        });
    }

    @Test
    void differentRestaurantBasketSurvivesRestoringTheExistingUnpaidOrder() {
        interact(() -> {
            createOtherRestaurant();
            int orderCount = context.orders.findAll().size();
            Long orderId = placeOrder();

            addMenuItemFromRestaurant("Checkout Test Bistro", "Test Pasta");
            navigateToCheckout();

            assertEquals(orderId, context.checkoutSession.getOrderId());
            assertBasketContains(testMenuItemId, 1);
            assertOrderContainsOnly(orderId, "Shawarma", 2);
            assertEquals(orderCount + 1, context.orders.findAll().size());
            assertLabel(I18n.t("payment.heading"));
            assertTrue(containsLabel(checkoutPane(),
                    I18n.t("checkout.activeOrder") + " #" + orderId));
            assertTrue(containsLabel(checkoutPane(), I18n.t("checkout.newBasket") + " ("
                    + I18n.t("checkout.separateFromActiveOrder") + " #" + orderId + ")"));
        });
    }

    @Test
    void cancellingActiveOrderReleasesCheckoutAndAllowsNewOrderFromPendingBasket() {
        interact(() -> {
            createOtherRestaurant();
            int orderCount = context.orders.findAll().size();
            Long cancelledOrderId = placeOrder();
            addMenuItemFromRestaurant("Checkout Test Bistro", "Test Pasta");

            context.orderService.cancelOrder(cancelledOrderId);
            navigateToCheckout();

            assertFalse(context.checkoutSession.hasActiveOrder());
            assertBasketContains(testMenuItemId, 1);
            assertLabel(I18n.t("checkout.orderCancelled"));
            assertEquals(OrderStatus.CANCELLED,
                    context.orderService.getOrder(cancelledOrderId).getStatus());
            assertThrows(InvalidPaymentException.class, () -> context.paymentService.payCash(
                    cancelledOrderId, context.orderService.getOrder(cancelledOrderId)
                            .getBill().getFinalTotal()));
            assertTrue(context.paymentService.getPayments(cancelledOrderId).isEmpty());

            Long replacementOrderId = placeOrder();
            Order replacementOrder = context.orderService.getOrder(replacementOrderId);
            assertNotEquals(cancelledOrderId, replacementOrderId);
            assertEquals(testRestaurantId, replacementOrder.getRestaurantId());
            assertEquals(1, replacementOrder.getItems().size());
            assertEquals("Test Pasta", replacementOrder.getItems().get(0).getName());
            assertEquals(orderCount + 2, context.orders.findAll().size());
            assertEquals(OrderStatus.CANCELLED,
                    context.orderService.getOrder(cancelledOrderId).getStatus());
        });
    }

    @Test
    void failedBillPersistenceRollsBackMutationAndRetriesSameOrder() {
        interact(() -> {
            FailOnceAfterBillMutationOrderRepository failingRepository =
                    new FailOnceAfterBillMutationOrderRepository(context.orders);
            setFinalField(context, "billing", new BillingService(
                    failingRepository, context.restaurants, new DeliveryFeeCalculator()));
            int orderCount = context.orders.findAll().size();

            Long orderId = placeOrder();

            assertNotNull(failingRepository.billAtFailure);
            assertEquals("billing repository failure", failingRepository.failure.getMessage());
            assertNull(context.orders.findById(orderId).orElseThrow().getBill());
            assertEquals(orderId, context.checkoutSession.getOrderId());
            assertTrue(context.basket.isEmpty());
            assertEquals(orderCount + 1, context.orders.findAll().size());
            assertLabel(I18n.t("billing.pending"));

            addMenuItemFromRestaurant("Nablus Grill", "Falafel Plate");
            navigateToCheckout();
            press("order.place");

            assertEquals(orderId, context.checkoutSession.getOrderId());
            assertNotNull(context.orders.findById(orderId).orElseThrow().getBill());
            assertEquals(orderCount + 1, context.orders.findAll().size());
            assertEquals(2, failingRepository.saveAttempts);
            assertBasketContains(context.menu.findAll().stream()
                    .filter(item -> item.getName().equals("Falafel Plate"))
                    .findFirst().orElseThrow().getId(), 1);
            assertLabel(I18n.t("payment.heading"));
            press("payment.payCash");
            assertTrue(context.paymentService.isPaid(orderId));
            assertEquals(1, context.paymentService.getPayments(orderId).size());
            press("payment.paid");
            assertEquals(1, context.paymentService.getPayments(orderId).size());
        });
    }

    @Test
    void checkoutDoesNotRestoreAnotherCustomersActiveOrder() {
        interact(() -> {
            Long orderId = placeOrder();
            User otherCustomer = context.users.save(new User(
                    "checkout-other-customer", "test", "Other Customer", Role.CUSTOMER));
            replacementUserId = otherCustomer.getId();
            context.currentUser = otherCustomer;
            navigateToCheckout();

            assertFalse(context.checkoutSession.hasActiveOrder());
            assertNull(context.currentOrderId);
            assertEquals(I18n.t("checkout.sessionMismatch"), visibleStatusMessage());
            assertFalse(hasLabel(I18n.t("payment.heading")));
            assertTrue(context.orders.findById(orderId).isPresent());
            assertEquals(1, createdOrderIds.size());
        });
    }

    @Test
    void paymentActionForAnotherCustomersOrderRemovesItsPaymentDetails() {
        interact(() -> {
            Long orderId = placeOrder();
            User otherCustomer = context.users.save(new User(
                    "checkout-payment-other", "test", "Other Customer", Role.CUSTOMER));
            replacementUserId = otherCustomer.getId();
            context.currentUser = otherCustomer;

            press("payment.payCash");

            assertFalse(context.checkoutSession.hasActiveOrder());
            assertNull(context.currentOrderId);
            assertEquals(I18n.t("checkout.sessionMismatch"), visibleStatusMessage());
            assertFalse(hasLabel(I18n.t("payment.heading")));
            assertTrue(context.paymentService.getPayments(orderId).isEmpty());
        });
    }

    @Test
    void alreadyPaidOrderWithStaleCheckoutSessionIsReleasedOnReturn() {
        interact(() -> {
            int orderCount = context.orders.findAll().size();
            Long orderId = placeOrder();
            BigDecimal due = context.orderService.getOrder(orderId).getBill().getFinalTotal();

            context.paymentService.payCash(orderId, due);
            assertEquals(orderId, context.checkoutSession.getOrderId());

            navigateToCheckout();

            assertFalse(context.checkoutSession.hasActiveOrder());
            assertLabel(I18n.t("payment.success"));
            assertFalse(hasExactLabel(I18n.t("payment.heading")));
            assertEquals(1, context.paymentService.getPayments(orderId).size());
            assertEquals(orderCount + 1, context.orders.findAll().size());
            press("order.place");
            assertEquals(orderCount + 1, context.orders.findAll().size());
        });
    }

    @Test
    void missingPersistedOrderReleasesSessionAndPreservesNewBasket() {
        interact(() -> {
            createOtherRestaurant();
            int orderCount = context.orders.findAll().size();
            Long staleOrderId = placeOrder();
            addMenuItemFromRestaurant("Checkout Test Bistro", "Test Pasta");
            removeRecord(context.orders, staleOrderId);

            navigateToCheckout();

            assertFalse(context.checkoutSession.hasActiveOrder());
            assertNull(context.currentOrderId);
            assertBasketContains(testMenuItemId, 1);
            assertEquals(I18n.t("checkout.orderUnavailable"), visibleStatusMessage());

            Long replacementOrderId = placeOrder();
            Order replacementOrder = context.orderService.getOrder(replacementOrderId);
            assertNotEquals(staleOrderId, replacementOrderId);
            assertEquals(testRestaurantId, replacementOrder.getRestaurantId());
            assertEquals("Test Pasta", replacementOrder.getItems().get(0).getName());
            assertEquals(orderCount + 1, context.orders.findAll().size());
        });
    }

    @Test
    void addingFromDifferentRestaurantDoesNotMixOrReplacePendingBasket() {
        interact(() -> {
            createOtherRestaurant();
            MenuItem existingItem = context.menu.findAll().stream()
                    .filter(item -> item.getName().equals("Shawarma"))
                    .findFirst().orElseThrow();

            addMenuItemFromRestaurant("Checkout Test Bistro", "Test Pasta");

            assertEquals(1, context.basket.size());
            assertEquals(existingItem.getId(), context.basket.get(0).getMenuItemId());
            assertEquals(2, context.basket.get(0).getQuantity());
            assertEquals(existingItem.getRestaurantId(), context.selectedRestaurantId);
            RestaurantMenuPane menuPane = (RestaurantMenuPane) currentPage();
            Label basketMessage = findNode(menuPane, Label.class,
                    label -> I18n.t("basket.singleRestaurant").equals(label.getText()));
            assertNotNull(basketMessage);
            assertTrue(basketMessage.getStyleClass().contains("error-label"));
        });
    }

    @Test
    void transientOrderLookupFailureKeepsActiveSessionForRetry() {
        interact(() -> {
            Long orderId = placeOrder();
            int orderCount = context.orders.findAll().size();
            OrderService failingOrderService = spy(originalOrderService);
            doThrow(new IllegalStateException("temporary order lookup failure"))
                    .when(failingOrderService).getOrder(orderId);
            setFinalField(context, "orderService", failingOrderService);

            navigateToCheckout();

            assertTrue(context.checkoutSession.hasActiveOrder());
            assertLabel("temporary order lookup failure");
            press("order.place");
            assertEquals(orderId, context.checkoutSession.getOrderId());
            assertEquals(orderCount, context.orders.findAll().size());
            assertLabel("temporary order lookup failure");
        });
    }

    @Test
    void newOrderBillingFailureDoesNotShowPreviousPaymentSuccess() {
        interact(() -> {
            int orderCount = context.orders.findAll().size();
            Long orderAId = placeOrder();
            Order orderA = context.orderService.getOrder(orderAId);
            BigDecimal orderATotal = orderA.getBill().getFinalTotal();

            press("payment.payCash");

            assertTrue(context.paymentService.isPaid(orderAId));
            assertEquals(1, context.paymentService.getPayments(orderAId).size());

            createOtherRestaurant();
            context.selectedRestaurantId = testRestaurantId;
            context.basket.add(new OrderItemRequest(testMenuItemId, 1));

            FailOnceAfterBillMutationOrderRepository failingRepository =
                    new FailOnceAfterBillMutationOrderRepository(context.orders);
            setFinalField(context, "billing", new BillingService(
                    failingRepository, context.restaurants, new DeliveryFeeCalculator()));

            press("order.place");

            Long orderBId = context.currentOrderId;
            createdOrderIds.add(orderBId);
            Order orderB = context.orderService.getOrder(orderBId);
            assertNotEquals(orderAId, orderBId);
            assertNotNull(failingRepository.billAtFailure);
            assertNull(orderB.getBill());
            assertEquals(OrderStatus.PENDING, orderB.getStatus());
            assertEquals(testMenuItemId, orderB.getItems().get(0).getMenuItemId());
            assertEquals(orderCount + 2, context.orders.findAll().size());
            assertTrue(context.basket.isEmpty());
            assertEquals(orderBId, context.checkoutSession.getOrderId());
            assertEquals(I18n.t("order.created") + " #" + orderBId
                            + ". " + I18n.t("billing.pending"),
                    visibleStatusMessage());
            assertFalse(hasLabel(I18n.t("payment.success")));
            assertFalse(hasLabel(I18n.t("payment.heading")));
            assertFalse(hasButton("payment.paid"));
            assertFalse(hasButton("order.viewStatus"));
            assertFalse(containsLabel(checkoutPane(), orderATotal.toPlainString()));
            assertEquals(1, context.paymentService.getPayments(orderAId).size());
            assertTrue(context.paymentService.isPaid(orderAId));

            press("order.place");

            orderB = context.orderService.getOrder(orderBId);
            assertNotNull(orderB.getBill());
            assertEquals(orderBId, context.checkoutSession.getOrderId());
            assertEquals(orderCount + 2, context.orders.findAll().size());
            assertEquals(2, failingRepository.saveAttempts);
            assertEquals(1, context.paymentService.getPayments(orderAId).size());
            assertEquals(0, context.paymentService.getPayments(orderBId).size());

            press("payment.payCash");
            assertTrue(context.paymentService.isPaid(orderBId));
            assertEquals(1, context.paymentService.getPayments(orderAId).size());
            assertEquals(1, context.paymentService.getPayments(orderBId).size());
            press("payment.paid");
            assertEquals(1, context.paymentService.getPayments(orderBId).size());
        });
    }

    private Long placeOrder() {
        fillAddress();
        press("location.select");
        press("order.place");
        assertNotNull(context.currentOrderId);
        Long createdOrderId = context.currentOrderId;
        if (!createdOrderIds.contains(createdOrderId)) {
            createdOrderIds.add(createdOrderId);
        }
        return createdOrderId;
    }

    private void createOtherRestaurant() {
        Restaurant restaurant = context.restaurants.save(new Restaurant(
                "Checkout Test Bistro", true, 32.2212, 35.2545, 50.0, BigDecimal.ZERO));
        testRestaurantId = restaurant.getId();
        MenuItem item = context.menu.save(new MenuItem(
                testRestaurantId, "Test Pasta", new BigDecimal("11.00"), true));
        testMenuItemId = item.getId();
    }

    private void addMenuItemFromRestaurant(String restaurantName, String itemName) {
        navigateToRestaurants();
        RestaurantCatalogPane catalog = (RestaurantCatalogPane) currentPage();
        Label restaurantLabel = findNode(catalog, Label.class,
                label -> restaurantName.equals(label.getText()));
        assertNotNull(restaurantLabel, "restaurant catalog should show " + restaurantName);
        VBox cardBody = (VBox) restaurantLabel.getParent();
        Button menuButton = findNode(cardBody, Button.class,
                button -> I18n.t("restaurant.viewMenu").equals(button.getText()));
        assertNotNull(menuButton, "restaurant card should provide a menu action");
        menuButton.fire();

        RestaurantMenuPane menuPane = (RestaurantMenuPane) currentPage();
        Button addButton = findNode(menuPane, Button.class,
                button -> I18n.t("menu.add").equals(button.getText())
                        && containsLabel(button.getParent(), itemName));
        assertNotNull(addButton, "menu should show add action for " + itemName);
        addButton.fire();
    }

    private void navigateToRestaurants() {
        VBox sidebar = (VBox) mainView.getRoot().getLeft();
        findNode(sidebar, Button.class,
                button -> I18n.t("nav.restaurants").equals(button.getText())).fire();
    }

    private void navigateToCheckout() {
        VBox sidebar = (VBox) mainView.getRoot().getLeft();
        findNode(sidebar, Button.class,
                button -> I18n.t("nav.checkout").equals(button.getText())).fire();
    }

    private Parent currentPage() {
        ScrollPane scrollPane = (ScrollPane) mainView.getRoot().getCenter();
        VBox content = (VBox) scrollPane.getContent();
        return (Parent) content.getChildren().get(0);
    }

    private void assertBasketContains(Long menuItemId, int quantity) {
        assertEquals(1, context.basket.size());
        assertEquals(menuItemId, context.basket.get(0).getMenuItemId());
        assertEquals(quantity, context.basket.get(0).getQuantity());
    }

    private void assertOrderContainsOnly(Long orderId, String itemName, int quantity) {
        Order order = context.orderService.getOrder(orderId);
        assertEquals(1, order.getItems().size());
        assertEquals(itemName, order.getItems().get(0).getName());
        assertEquals(quantity, order.getItems().get(0).getQuantity());
    }

    private String visibleStatusMessage() {
        return checkoutPane().getChildren().stream()
                .filter(Label.class::isInstance)
                .map(Label.class::cast)
                .filter(label -> !label.getText().isBlank())
                .filter(label -> label.getStyleClass().contains("error-label")
                        || label.getStyleClass().contains("warning-label"))
                .map(Label::getText)
                .findFirst().orElse("");
    }

    private static boolean containsLabel(Node node, String text) {
        if (node instanceof Label && text.equals(((Label) node).getText())) {
            return true;
        }
        if (node instanceof Parent) {
            for (Node child : ((Parent) node).getChildrenUnmodifiable()) {
                if (containsLabel(child, text)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static <T extends Node> T findNode(
            Parent parent, Class<T> type, Predicate<T> condition) {
        for (Node child : parent.getChildrenUnmodifiable()) {
            if (type.isInstance(child) && condition.test(type.cast(child))) {
                return type.cast(child);
            }
            if (child instanceof Parent) {
                T found = findNode((Parent) child, type, condition);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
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

    private boolean hasExactLabel(String text) {
        return checkoutPane().getChildren().stream()
                .filter(Label.class::isInstance)
                .map(Label.class::cast)
                .anyMatch(candidate -> text.equals(candidate.getText()));
    }

    private boolean hasButton(String key) {
        return checkoutPane().getChildren().stream()
                .filter(Button.class::isInstance)
                .map(Button.class::cast)
                .anyMatch(button -> I18n.t(key).equals(button.getText()));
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

    private static final class FailOnceAfterBillMutationOrderRepository implements OrderRepository {
        private final OrderRepository delegate;
        private final RuntimeException failure =
                new IllegalStateException("billing repository failure");
        private Bill billAtFailure;
        private int saveAttempts;
        private boolean failed;

        private FailOnceAfterBillMutationOrderRepository(OrderRepository delegate) {
            this.delegate = delegate;
        }

        @Override
        public Order save(Order order) {
            saveAttempts++;
            if (!failed && order.getBill() != null) {
                failed = true;
                billAtFailure = order.getBill();
                throw failure;
            }
            return delegate.save(order);
        }

        @Override
        public Optional<Order> findById(Long id) {
            return delegate.findById(id);
        }

        @Override
        public List<Order> findAll() {
            return delegate.findAll();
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

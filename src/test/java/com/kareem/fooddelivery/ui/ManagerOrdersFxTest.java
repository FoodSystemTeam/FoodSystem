package com.kareem.fooddelivery.ui;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;

import com.kareem.fooddelivery.dto.OrderItemRequest;
import com.kareem.fooddelivery.exception.AuthorizationException;
import com.kareem.fooddelivery.exception.IllegalOrderStateException;
import com.kareem.fooddelivery.model.Address;
import com.kareem.fooddelivery.model.Driver;
import com.kareem.fooddelivery.model.DriverStatus;
import com.kareem.fooddelivery.model.MenuItem;
import com.kareem.fooddelivery.model.Order;
import com.kareem.fooddelivery.model.OrderStatus;
import com.kareem.fooddelivery.model.User;
import com.kareem.fooddelivery.repository.InMemoryRepository;
import com.kareem.fooddelivery.service.OrderStatusService;
import java.lang.reflect.Field;
import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.stage.Stage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.testfx.framework.junit5.ApplicationTest;

class ManagerOrdersFxTest extends ApplicationTest {
    private final AppContext context = AppContext.INSTANCE;
    private final Map<Driver, DriverStatus> originalStatuses = new HashMap<>();
    private I18n.Language language;
    private User customer;
    private Order order;
    private Driver driver;
    private Scene scene;
    private final OrderStatusService originalStatusService = context.statusService;

    @Override
    public void start(Stage stage) {
        language = I18n.current();
        I18n.setLanguage(I18n.Language.EN);
        context.clearSession();
        customer = context.auth.login("customer1", "pass123");
        context.currentUser = context.auth.login("manager1", "admin123");
        MenuItem item = context.menu.findAll().stream()
                .filter(m -> "Shawarma".equals(m.getName())).findFirst().orElseThrow();
        order = context.orderService.placeOrder(customer.getId(), item.getRestaurantId(),
                List.of(new OrderItemRequest(item.getId(), 2)),
                new Address("Main Street", "Nablus", 32.222, 35.255));

        for (Driver candidate : context.drivers.findAll()) {
            originalStatuses.put(candidate, candidate.getStatus());
            candidate.setStatus(DriverStatus.BUSY);
        }
        driver = originalStatuses.keySet().stream()
                .filter(d -> "Ahmad".equals(d.getName())).findFirst().orElseThrow();
        driver.setStatus(DriverStatus.AVAILABLE);
        scene = new Scene(new ManagerView().getRoot(), 1100, 750);
        stage.setScene(scene);
        stage.show();
    }

    @AfterEach
    void restoreContext() {
        interact(() -> {
            setFinalField(context, "statusService", originalStatusService);
            originalStatuses.forEach(Driver::setStatus);
            context.clearSession();
            I18n.setLanguage(language);
            if (order == null) {
                return;
            }
            // Like CheckoutPaneFxTest, remove only our record from the shared, save-only repository.
            try {
                Field store = InMemoryRepository.class.getDeclaredField("store");
                store.setAccessible(true);
                ((Map<?, ?>) store.get(context.orders)).remove(order.getId());
            } catch (ReflectiveOperationException ex) {
                throw new AssertionError(ex);
            }
        });
    }

    @Test
    void managerListShowsCustomerItemsAndUnpaidTotal() {
        interact(() -> {
            visibleLabel(I18n.t("orders.manageHeading"));
            visibleLabel(orderTitle());
            visibleLabel(I18n.t("order.customer") + ": " + customer.getFullName());
            visibleLabel(I18n.t("order.items") + ": 2x Shawarma");
            visibleLabel(I18n.t("order.total") + ": 25.00");
            visibleLabel(I18n.t("payment.status") + ": " + I18n.t("payment.unpaid"));
            openCard("order.manage");
            visibleLabel(I18n.t("order.statusHeading"));
            visibleLabel(orderTitle());
            assertEquals(order.getId(), context.currentOrderId);
            assertProgress(OrderStatus.PENDING);
            press("back");
            visibleLabel(I18n.t("orders.manageHeading"));
        });
    }

    @Test
    void assignmentShowsDriverAndRemovesAssignmentAction() {
        interact(() -> {
            openCard("order.manage");
            press("order.assignDriver");
            assertEquals(driver.getId(), order.getDriverId());
            assertEquals(DriverStatus.BUSY, driver.getStatus());
            visibleLabel(I18n.t("order.driver") + ": Ahmad (32.2215, 35.2548)");
            assertNoButton("order.assignDriver");
            press("back");
            visibleLabel(I18n.t("order.driver") + ": Ahmad (32.2215, 35.2548)");
        });
    }

    @Test
    void deliveryUpdatesProgressAndReleasesDriver() {
        interact(() -> {
            openCard("order.manage");
            press("order.assignDriver");
            assertEquals(DriverStatus.BUSY, driver.getStatus());
            advance("order.confirm", OrderStatus.CONFIRMED);
            advance("order.prepare", OrderStatus.PREPARING);
            advance("order.ready", OrderStatus.READY);
            advance("order.outForDelivery", OrderStatus.OUT_FOR_DELIVERY);
            advance("order.delivered", OrderStatus.DELIVERED);
            assertEquals(DriverStatus.AVAILABLE, driver.getStatus());
            assertNoButton("order.cancel");
            assertNoButton("order.assignDriver");
            press("back");
            visibleLabel(I18n.t("status.DELIVERED"));
        });
    }

    @Test
    void dispatchWithoutAssignedDriverShowsErrorAndKeepsOrderReady() {
        interact(() -> {
            openCard("order.manage");
            advance("order.confirm", OrderStatus.CONFIRMED);
            advance("order.prepare", OrderStatus.PREPARING);
            advance("order.ready", OrderStatus.READY);

            press("order.outForDelivery");

            visibleLabel(I18n.t("order.dispatchNeedsDriver"));
            assertEquals(OrderStatus.READY, order.getStatus());
            assertProgress(OrderStatus.READY);
        });
    }

    @Test
    void unrelatedDispatchFailureShowsItsActualError() {
        interact(() -> {
            openCard("order.manage");
            advance("order.confirm", OrderStatus.CONFIRMED);
            advance("order.prepare", OrderStatus.PREPARING);
            advance("order.ready", OrderStatus.READY);
            Button dispatchButton = button("order.outForDelivery");
            OrderStatusService failingStatusService = mock(OrderStatusService.class);
            doThrow(new IllegalOrderStateException("Dispatch persistence unavailable"))
                    .when(failingStatusService).updateStatus(order.getId(), OrderStatus.OUT_FOR_DELIVERY);
            setFinalField(context, "statusService", failingStatusService);

            dispatchButton.fire();

            visibleLabel(I18n.t("error.generic") + ": Dispatch persistence unavailable");
            assertTrue(lookup(I18n.t("order.dispatchNeedsDriver")).tryQuery().isEmpty());
            assertEquals(OrderStatus.READY, order.getStatus());
        });
    }

    @Test
    void staleStatusActionShowsErrorAfterOrderIsCancelledElsewhere() {
        interact(() -> {
            openCard("order.manage");
            Button confirmButton = button("order.confirm");
            context.orderService.cancelOrder(order.getId());

            confirmButton.fire();

            assertEquals(OrderStatus.CANCELLED, order.getStatus());
            visibleLabel(I18n.t("error.generic")
                    + ": Order is CANCELLED and cannot be modified");
        });
    }

    @Test
    void noEligibleDriverShowsErrorAndKeepsAssignmentAvailable() {
        interact(() -> {
            driver.setStatus(DriverStatus.BUSY);
            openCard("order.manage");
            press("order.assignDriver");
            visibleLabel(I18n.t("error.generic") + ": No eligible driver is available");
            assertNull(order.getDriverId());
            assertProgress(OrderStatus.PENDING);
            assertFalse(button("order.assignDriver").isDisabled());
        });
    }

    @Test
    void customerCanTrackOwnOrderButCannotManageIt() {
        interact(() -> {
            context.clearSession();
            context.currentUser = customer;
            MainView view = new MainView();
            scene.setRoot(view.getRoot());
            view.showOrders();
            scene.getRoot().applyCss();
            scene.getRoot().layout();
            openCard("order.viewStatus");
            visibleLabel(I18n.t("order.statusHeading"));
            visibleLabel(orderTitle());
            assertProgress(OrderStatus.PENDING);
            assertNoButton("order.assignDriver");
            assertNoButton("order.confirm");
            assertNoButton("order.cancel");
            assertThrows(AuthorizationException.class, () -> new ManagerOrdersPane(view));
        });
    }

    private String orderTitle() {
        return I18n.t("order.id") + " #" + order.getId();
    }

    private void openCard(String key) {
        Label title = lookup(orderTitle()).queryAs(Label.class);
        from(title.getParent().getParent()).lookup(I18n.t(key)).queryAs(Button.class).fire();
    }

    private void advance(String key, OrderStatus expected) {
        press(key);
        assertProgress(expected);
        assertNoButton(key);
    }

    private void assertProgress(OrderStatus expected) {
        assertEquals(expected, order.getStatus());
        String status = I18n.t("status." + expected.name());
        assertEquals(status, lookup(".status-pill").queryAs(Label.class).getText());
        assertEquals(status, lookup(".badge-primary").queryAs(Label.class).getText());
    }

    private void visibleLabel(String text) {
        Label label = lookup(text).queryAs(Label.class);
        assertTrue(label.isVisible() && label.isManaged(), text);
    }

    private Button button(String key) {
        return lookup(node -> node instanceof Button b && I18n.t(key).equals(b.getText())).queryAs(Button.class);
    }

    private void press(String key) {
        button(key).fire();
    }

    private void assertNoButton(String key) {
        assertTrue(lookup(node -> node instanceof Button b && I18n.t(key).equals(b.getText())).tryQuery().isEmpty(), key);
    }

    private static void setFinalField(Object target, String name, Object value) {
        try {
            Field field = target.getClass().getDeclaredField(name);
            field.setAccessible(true);
            field.set(target, value);
        } catch (ReflectiveOperationException ex) {
            throw new AssertionError(ex);
        }
    }
}

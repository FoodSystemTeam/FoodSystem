package com.kareem.fooddelivery.ui;

import com.kareem.fooddelivery.dto.OrderItemRequest;
import com.kareem.fooddelivery.exception.NotFoundException;
import com.kareem.fooddelivery.model.Address;
import com.kareem.fooddelivery.model.Bill;
import com.kareem.fooddelivery.model.MenuItem;
import com.kareem.fooddelivery.model.Order;
import com.kareem.fooddelivery.model.OrderStatus;
import com.kareem.fooddelivery.model.Payment;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class CheckoutPane extends VBox {
    private final AppNavigator navigator;
    private final List<Node> paymentSectionNodes = new ArrayList<>();
    private Label statusLabel;
    private VBox billCard;
    private VBox summaryCard;
    private Label totalValue;
    // Coordinate fields for customer location (Issue 02)
    private TextField latField;
    private TextField lonField;

    public CheckoutPane(AppNavigator navigator) {
        RoleGuard.requireCustomer();
        this.navigator = navigator;
        setSpacing(18);
        setPadding(new Insets(8));

        Label heading = new Label(I18n.t("checkout.heading"));
        heading.getStyleClass().add("heading");
        getChildren().add(heading);

        // Order summary (rebuilt whenever the cart changes so the UI always
        // reflects the shared basket in AppContext).
        summaryCard = new VBox(8);
        summaryCard.getStyleClass().add("elevated-card");
        summaryCard.setPadding(new Insets(18));
        getChildren().add(summaryCard);
        rebuildSummary();

        // Address form
        Label addrHeading = new Label(I18n.t("checkout.address"));
        addrHeading.getStyleClass().add("subheading");
        getChildren().add(addrHeading);

        Address currentAddress = AppContext.INSTANCE.deliveryAddress;

        TextField street = new TextField(currentAddress == null ? "" : currentAddress.getStreet());
        street.setPromptText(I18n.t("address.street"));
        street.getStyleClass().add("input");

        TextField city = new TextField(currentAddress == null ? "" : currentAddress.getCity());
        city.setPromptText(I18n.t("address.city"));
        city.getStyleClass().add("input");

        TextField contact = new TextField(AppContext.INSTANCE.deliveryContactNumber == null ? "" : AppContext.INSTANCE.deliveryContactNumber);
        contact.setPromptText(I18n.t("address.contact"));
        contact.getStyleClass().add("input");

        getChildren().addAll(city, street, contact);

        final Label selectedLocationLabel = new Label((currentAddress == null && (AppContext.INSTANCE.deliveryContactNumber == null || AppContext.INSTANCE.deliveryContactNumber.isBlank()))
                ? I18n.t("location.none")
                : (I18n.t("location.review") + ": " + (city.getText().trim().isEmpty() ? "" : city.getText().trim())
                + (street.getText().trim().isEmpty() ? "" : ", " + street.getText().trim())
                + (contact.getText().trim().isEmpty() ? "" : " | " + contact.getText().trim())));
        selectedLocationLabel.getStyleClass().add("muted");
        selectedLocationLabel.setWrapText(true);
        getChildren().add(selectedLocationLabel);

        Button selectLocationBtn = new Button(I18n.t("location.select"));
        selectLocationBtn.getStyleClass().add("secondary-button");
        selectLocationBtn.setMaxWidth(Double.MAX_VALUE);
        selectLocationBtn.setOnAction(e -> {
            try {
                String ci = city.getText().trim();
                String st = street.getText().trim();
                String phone = contact.getText().trim();
                if (ci.isEmpty() || st.isEmpty() || phone.isEmpty()) {
                    throw new IllegalArgumentException(I18n.t("address.invalid"));
                }
                if (!phone.matches("^[0-9+\\-\\s]{7,20}$")) {
                    throw new IllegalArgumentException(I18n.t("address.contactInvalid"));
                }
                Address addr = parseCustomerAddress(st, ci);
                AppContext.INSTANCE.deliveryContactNumber = phone;
                AppContext.INSTANCE.deliveryAddress = addr;
                selectedLocationLabel.setText(I18n.t("location.review") + ": " + ci + ", " + st + " | " + phone);
                statusLabel.setText(I18n.t("location.updated"));
                statusLabel.getStyleClass().setAll("success-label");
            } catch (Exception ex) {
                statusLabel.setText(I18n.t("error.generic") + ": " + ex.getMessage());
                statusLabel.getStyleClass().setAll("error-label");
            }
        });
        getChildren().add(selectLocationBtn);

        // Coordinate input fields for customer location (Issue 02)
        Label coordLabel = new Label(I18n.t("address.lat") + " / " + I18n.t("address.lon"));
        coordLabel.getStyleClass().add("muted");
        getChildren().add(coordLabel);

        latField = new TextField();
        latField.setPromptText(I18n.t("address.lat"));
        latField.getStyleClass().add("input");
        if (currentAddress != null) {
            latField.setText(Double.toString(currentAddress.getLatitude()));
        }
        getChildren().add(latField);

        Label lonLabel = new Label(I18n.t("address.lon"));
        lonLabel.getStyleClass().add("muted");
        getChildren().add(lonLabel);

        lonField = new TextField();
        lonField.setPromptText(I18n.t("address.lon"));
        lonField.getStyleClass().add("input");
        if (currentAddress != null) {
            lonField.setText(Double.toString(currentAddress.getLongitude()));
        }
        getChildren().add(lonField);

        Button placeBtn = new Button(I18n.t("order.place"));
        placeBtn.getStyleClass().add("primary-button");
        placeBtn.setMaxWidth(Double.MAX_VALUE);
        statusLabel = new Label();
        statusLabel.setWrapText(true);
        statusLabel.getStyleClass().add("muted");

        placeBtn.setOnAction(e -> {
            CheckoutSession checkoutSession = AppContext.INSTANCE.checkoutSession;
            if (checkoutSession.hasActiveOrder()) {
                Order activeOrder = resolveActiveCheckout();
                if (activeOrder != null) {
                    if (activeOrder.getBill() == null) {
                        recoverBill(activeOrder.getId());
                    } else {
                        statusLabel.setText(I18n.t("order.retry") + " #" + activeOrder.getId());
                        statusLabel.getStyleClass().setAll("warning-label");
                    }
                    return;
                }
                if (checkoutSession.hasActiveOrder()) {
                    return;
                }
            }
            if (AppContext.INSTANCE.basket.isEmpty()) {
                statusLabel.setText(I18n.t("basket.empty"));
                statusLabel.getStyleClass().setAll("error-label");
                return;
            }
            try {
                String st = street.getText().trim();
                String ci = city.getText().trim();
                String phone = contact.getText().trim();
                if (st.isEmpty() || ci.isEmpty() || phone.isEmpty()) {
                    throw new IllegalArgumentException(I18n.t("address.invalid"));
                }
                if (!phone.matches("^[0-9+\\-\\s]{7,20}$")) {
                    throw new IllegalArgumentException(I18n.t("address.contactInvalid"));
                }
                AppContext.INSTANCE.deliveryContactNumber = phone;
                Address addr = parseCustomerAddress(st, ci);
                AppContext.INSTANCE.deliveryAddress = addr;

                Long customerId = AppContext.INSTANCE.currentUser.getId();
                Long restaurantId = AppContext.INSTANCE.selectedRestaurantId;
                if (restaurantId == null) {
                    throw new IllegalStateException(I18n.t("restaurants.empty"));
                }
                List<OrderItemRequest> basket = List.copyOf(AppContext.INSTANCE.basket);
                Order placedOrder = AppContext.INSTANCE.orderService.placeOrder(
                        customerId, restaurantId, basket, addr);
                if (placedOrder == null || placedOrder.getId() == null) {
                    throw new IllegalStateException(I18n.t("order.creation.failed"));
                }

                Long orderId = placedOrder.getId();
                clearPreviousCheckoutDisplay();
                AppContext.INSTANCE.checkoutSession.startOrder(orderId);
                AppContext.INSTANCE.currentOrderId = orderId;
                AppContext.INSTANCE.basket.clear();
                AppContext.INSTANCE.selectedRestaurantId = null;
                rebuildSummary();
                navigator.refreshNavigation();
                recoverBill(orderId);
            } catch (Exception ex) {
                statusLabel.setText(I18n.t("error.generic") + ": " + ex.getMessage());
                statusLabel.getStyleClass().setAll("error-label");
            }
        });

        getChildren().addAll(placeBtn, statusLabel);
        restoreActiveCheckout();
    }

    private Address parseCustomerAddress(String street, String city) {
        String latText = latField == null ? "" : latField.getText().trim();
        String lonText = lonField == null ? "" : lonField.getText().trim();
        if (latText.isEmpty() || lonText.isEmpty()) {
            throw new IllegalArgumentException(I18n.t("address.invalidCoords"));
        }
        try {
            double lat = Double.parseDouble(latText);
            double lon = Double.parseDouble(lonText);
            if (!Double.isFinite(lat) || !Double.isFinite(lon)) {
                throw new IllegalArgumentException(I18n.t("address.invalidCoords"));
            }
            if (lat < -90.0 || lat > 90.0) {
                throw new IllegalArgumentException(I18n.t("address.invalidLat"));
            }
            if (lon < -180.0 || lon > 180.0) {
                throw new IllegalArgumentException(I18n.t("address.invalidLon"));
            }
            return new Address(street, city, lat, lon);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(I18n.t("address.invalidCoords"), ex);
        }
    }

    private void restoreActiveCheckout() {
        Order activeOrder = resolveActiveCheckout();
        if (activeOrder == null) {
            return;
        }

        Bill bill = activeOrder.getBill();
        if (bill == null) {
            showBillingPending(activeOrder.getId());
        } else {
            completeCheckout(activeOrder.getId(), bill);
        }
    }

    private Order resolveActiveCheckout() {
        CheckoutSession checkoutSession = AppContext.INSTANCE.checkoutSession;
        Long activeOrderId = checkoutSession.getOrderId();
        if (activeOrderId == null) {
            return null;
        }

        Order order;
        try {
            order = AppContext.INSTANCE.orderService.getOrder(activeOrderId);
        } catch (NotFoundException ex) {
            releaseUnavailableOrder(activeOrderId);
            showCheckoutMessage("checkout.orderUnavailable", "warning-label");
            return null;
        } catch (RuntimeException ex) {
            showError(ex);
            return null;
        }

        if (AppContext.INSTANCE.currentUser == null
                || !Objects.equals(order.getCustomerId(), AppContext.INSTANCE.currentUser.getId())) {
            clearMismatchedOrder(activeOrderId);
            showCheckoutMessage("checkout.sessionMismatch", "error-label");
            return null;
        }
        if (order.getStatus() == OrderStatus.CANCELLED) {
            checkoutSession.clearIfOrder(activeOrderId);
            showCheckoutMessage("checkout.orderCancelled", "warning-label");
            return null;
        }
        try {
            if (AppContext.INSTANCE.paymentService.isPaid(activeOrderId)) {
                checkoutSession.clearIfOrder(activeOrderId);
                showCheckoutMessage("payment.success", "success-label");
                return null;
            }
        } catch (RuntimeException ex) {
            showError(ex);
            return null;
        }
        if (order.getStatus().isFinal() && order.getBill() == null) {
            releaseUnavailableOrder(activeOrderId);
            showCheckoutMessage("checkout.orderUnavailable", "warning-label");
            return null;
        }

        AppContext.INSTANCE.currentOrderId = activeOrderId;
        return order;
    }

    private void recoverBill(Long persistedOrderId) {
        Bill bill;
        try {
            Order order = resolveActiveCheckout();
            if (order == null || !persistedOrderId.equals(order.getId())) {
                return;
            }
            bill = order.getBill();
            if (bill == null) {
                AppContext.INSTANCE.billing.calculateBill(persistedOrderId);
                Order billedOrder = resolveActiveCheckout();
                if (billedOrder == null || !persistedOrderId.equals(billedOrder.getId())) {
                    return;
                }
                bill = billedOrder.getBill();
                if (bill == null) {
                    throw new IllegalStateException(I18n.t("billing.pending"));
                }
            }
        } catch (RuntimeException billEx) {
            showBillingPending(persistedOrderId);
            return;
        }
        completeCheckout(persistedOrderId, bill);
    }

    private void showCheckoutMessage(String key, String styleClass) {
        statusLabel.setText(I18n.t(key));
        statusLabel.getStyleClass().setAll(styleClass);
    }

    private void clearMismatchedOrder(Long activeOrderId) {
        releaseUnavailableOrder(activeOrderId);
    }

    private void releaseUnavailableOrder(Long activeOrderId) {
        AppContext.INSTANCE.checkoutSession.clearIfOrder(activeOrderId);
        removeCheckoutPaymentDetails();
        if (Objects.equals(AppContext.INSTANCE.currentOrderId, activeOrderId)) {
            AppContext.INSTANCE.currentOrderId = null;
            navigator.refreshNavigation();
        }
    }

    private void removeCheckoutPaymentDetails() {
        if (billCard != null) {
            getChildren().remove(billCard);
            billCard = null;
        }
        getChildren().removeAll(paymentSectionNodes);
        paymentSectionNodes.clear();
    }

    private void showError(RuntimeException ex) {
        statusLabel.setText(I18n.t("error.generic") + ": " + ex.getMessage());
        statusLabel.getStyleClass().setAll("error-label");
    }

    private void showBillingPending(Long persistedOrderId) {
        statusLabel.setText(I18n.t("order.created") + " #" + persistedOrderId
                + ". " + I18n.t("billing.pending"));
        statusLabel.getStyleClass().setAll("warning-label");
    }

    private void clearPreviousCheckoutDisplay() {
        removeCheckoutPaymentDetails();
        statusLabel.setText("");
        statusLabel.getStyleClass().setAll("muted");
    }

    private void completeCheckout(Long persistedOrderId, Bill bill) {
        rebuildSummary();
        AppContext.INSTANCE.currentOrderId = persistedOrderId;
        statusLabel.setText(I18n.t("order.created") + " #" + persistedOrderId);
        statusLabel.getStyleClass().setAll("success-label");
        showBillBreakdown(persistedOrderId, bill);
        showPaymentSection(persistedOrderId, bill.getFinalTotal());
    }

    private void showBillBreakdown(Long orderId, Bill bill) {
        if (billCard != null) {
            getChildren().remove(billCard);
        }
        billCard = new VBox(6);
        billCard.getStyleClass().add("card");
        billCard.setPadding(new Insets(14));
        billCard.getChildren().addAll(
                new Label(I18n.t("checkout.activeOrder") + " #" + orderId),
                billRow(I18n.t("bill.items"), bill.getItemsTotal()),
                billRow(I18n.t("bill.delivery"), bill.getDeliveryFee()),
                billRow(I18n.t("bill.discount"), bill.getDiscount()),
                billRow(I18n.t("bill.total"), bill.getFinalTotal())
        );
        getChildren().add(billCard);
    }

    private HBox billRow(String label, BigDecimal value) {
        HBox row = new HBox(8);
        Label l = new Label(label);
        l.getStyleClass().add("muted");
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        Label v = new Label(value.toPlainString());
        v.getStyleClass().add("muted");
        row.getChildren().addAll(l, sp, v);
        return row;
    }

    private void showPaymentSection(Long oid, BigDecimal due) {
        getChildren().removeAll(paymentSectionNodes);
        paymentSectionNodes.clear();

        Label payHeading = new Label(I18n.t("payment.heading"));
        payHeading.getStyleClass().add("subheading");

        // Issue 04: Check if payment was already processed
        boolean paymentProcessed = isPaymentProcessed(oid);

        TextField amount = new TextField(due != null ? due.toPlainString() : "");
        amount.setPromptText(I18n.t("payment.amount"));
        amount.getStyleClass().add("input");

        Button payBtn = new Button(I18n.t("payment.payCash"));
        payBtn.getStyleClass().add("primary-button");
        payBtn.setMaxWidth(Double.MAX_VALUE);
        Label payStatus = new Label();
        payStatus.setWrapText(true);

        // Issue 04: Disable button after successful payment, re-enable on failure
        if (paymentProcessed) {
            payBtn.setDisable(true);
            payBtn.setText(I18n.t("payment.paid"));
        } else {
            payBtn.setDisable(false);
            payBtn.setText(I18n.t("payment.payCash"));
        }

        payBtn.setOnAction(e -> {
            try {
                if (oid == null) {
                    throw new IllegalStateException(I18n.t("order.creation.failed"));
                }
                Order order = AppContext.INSTANCE.orderService.getOrder(oid);
                if (AppContext.INSTANCE.currentUser == null
                        || !Objects.equals(order.getCustomerId(), AppContext.INSTANCE.currentUser.getId())) {
                    clearMismatchedOrder(oid);
                    showCheckoutMessage("checkout.sessionMismatch", "error-label");
                    return;
                }
                if (order.getStatus() == OrderStatus.CANCELLED) {
                    AppContext.INSTANCE.checkoutSession.clearIfOrder(oid);
                    removeCheckoutPaymentDetails();
                    showCheckoutMessage("checkout.orderCancelled", "warning-label");
                    return;
                }
                if (AppContext.INSTANCE.paymentService.isPaid(oid)) {
                    payBtn.setDisable(true);
                    payStatus.setText(I18n.t("payment.success"));
                    payStatus.getStyleClass().setAll("success-label");
                    AppContext.INSTANCE.checkoutSession.clearIfOrder(oid);
                    return;
                }
                BigDecimal amt = new BigDecimal(amount.getText().trim());
                Payment payment = AppContext.INSTANCE.paymentService.payCash(oid, amt);
                AppContext.INSTANCE.checkoutSession.clearIfOrder(oid);
                payStatus.setText(I18n.t("payment.success") + " (" + payment.getStatus() + ")");
                payStatus.getStyleClass().setAll("success-label");

                // Issue 04: Disable button after successful payment
                payBtn.setDisable(true);
                payBtn.setText(I18n.t("payment.paid"));
            } catch (Exception ex) {
                payStatus.setText(I18n.t("payment.failed") + ": " + ex.getMessage());
                payStatus.getStyleClass().setAll("error-label");
                // Issue 04: Re-enable button on failure
                payBtn.setDisable(false);
            }
        });

        Button statusBtn = new Button(I18n.t("order.viewStatus"));
        statusBtn.getStyleClass().add("secondary-button");
        statusBtn.setOnAction(e -> navigator.showOrderStatus(oid));

        paymentSectionNodes.addAll(List.of(payHeading, amount, payBtn, payStatus, statusBtn));
        getChildren().addAll(paymentSectionNodes);
        if (paymentProcessed) {
            AppContext.INSTANCE.checkoutSession.clearIfOrder(oid);
        }
    }

    // Track payment state - simple in-memory check
    private boolean isPaymentProcessed(Long orderId) {
        if (orderId == null) return false;
        List<Payment> payments = AppContext.INSTANCE.paymentService.getPayments(orderId);
        return payments.stream().anyMatch(p -> p.getStatus() == com.kareem.fooddelivery.model.PaymentStatus.PAID);
    }

    /**
     * Rebuild the cart summary from the shared basket in {@link AppContext#basket}.
     * The basket is the single source of truth; this view never keeps a separate copy.
     * Each cart item shows its current quantity, + / - controls, a Remove action, and
     * its line subtotal. The cart total is recalculated after every change.
     */
    private void rebuildSummary() {
        summaryCard.getChildren().clear();

        String summaryHeading = I18n.t("checkout.summary");
        Long activeOrderId = AppContext.INSTANCE.checkoutSession.getOrderId();
        if (!AppContext.INSTANCE.basket.isEmpty() && activeOrderId != null) {
            summaryHeading = I18n.t("checkout.newBasket") + " ("
                    + I18n.t("checkout.separateFromActiveOrder") + " #" + activeOrderId + ")";
        }
        Label summaryTitle = new Label(summaryHeading);
        summaryTitle.getStyleClass().add("subheading");
        summaryCard.getChildren().add(summaryTitle);

        List<OrderItemRequest> basket = AppContext.INSTANCE.basket;
        if (basket.isEmpty()) {
            Label empty = new Label(I18n.t("basket.empty"));
            empty.getStyleClass().add("muted");
            empty.setWrapText(true);
            summaryCard.getChildren().add(empty);

            HBox totalRow = new HBox(8);
            Label totalLabel = new Label(I18n.t("bill.items"));
            totalLabel.getStyleClass().add("subheading");
            Region sp = new Region();
            HBox.setHgrow(sp, Priority.ALWAYS);
            totalValue = new Label("0.00  (0)");
            totalValue.getStyleClass().add("subheading");
            totalRow.getChildren().addAll(totalLabel, sp, totalValue);
            summaryCard.getChildren().add(totalRow);
            return;
        }

        BigDecimal subtotal = BigDecimal.ZERO;
        int totalQty = 0;

        for (int i = 0; i < basket.size(); i++) {
            OrderItemRequest req = basket.get(i);
            MenuItem mi = AppContext.INSTANCE.menu.findById(req.getMenuItemId()).orElse(null);
            String name = mi != null ? mi.getName() : ("#" + req.getMenuItemId());
            BigDecimal unit = mi != null ? mi.getPrice() : BigDecimal.ZERO;
            BigDecimal line = unit.multiply(BigDecimal.valueOf(req.getQuantity()));
            subtotal = subtotal.add(line);
            totalQty += req.getQuantity();

            QuantitySelector qty = new QuantitySelector(1, 20, req.getQuantity());
            qty.setMinWidth(110);

            Button removeBtn = new Button(I18n.t("cart.remove"));
            removeBtn.getStyleClass().addAll("secondary-button", "cart-remove");
            removeBtn.setMinWidth(70);

            Label lineName = new Label(name + "  ×  " + req.getQuantity());
            lineName.getStyleClass().add("muted");
            lineName.setWrapText(true);

            Label unitPrice = new Label(unit.toPlainString());
            unitPrice.getStyleClass().add("muted");

            Label lineTotal = new Label(line.toPlainString());
            lineTotal.getStyleClass().add("subheading");

            int index = i;
            OrderItemRequest original = req;
            qty.valueProperty().addListener((obs, old, nv) -> {
                int q = nv.intValue();
                OrderItemRequest current = basket.get(index);
                if (q == current.getQuantity()) {
                    return;
                }
                // Quantity cannot drop below 1 (QuantitySelector enforces min); remove
                // the item explicitly via the Remove button when it reaches zero.
                basket.set(index, new OrderItemRequest(original.getMenuItemId(), q));
                rebuildSummary();
            });

            removeBtn.setOnAction(e -> {
                basket.remove(index);
                rebuildSummary();
            });

            HBox lineRow = new HBox(10);
            lineRow.setAlignment(Pos.CENTER_LEFT);
            Region sp = new Region();
            HBox.setHgrow(sp, Priority.ALWAYS);
            lineRow.getChildren().addAll(qty, lineName, removeBtn, sp, unitPrice, lineTotal);
            summaryCard.getChildren().add(lineRow);
        }

        HBox totalRow = new HBox(8);
        Label totalLabel = new Label(I18n.t("bill.items"));
        totalLabel.getStyleClass().add("subheading");
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        totalValue = new Label(subtotal.toPlainString() + "  (" + totalQty + ")");
        totalValue.getStyleClass().add("subheading");
        totalRow.getChildren().addAll(totalLabel, sp, totalValue);
        summaryCard.getChildren().add(totalRow);
    }
}

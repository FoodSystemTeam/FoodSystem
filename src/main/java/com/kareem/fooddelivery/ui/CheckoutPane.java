package com.kareem.fooddelivery.ui;

import com.kareem.fooddelivery.dto.OrderItemRequest;
import com.kareem.fooddelivery.model.Address;
import com.kareem.fooddelivery.model.Bill;
import com.kareem.fooddelivery.model.MenuItem;
import com.kareem.fooddelivery.model.Order;
import com.kareem.fooddelivery.model.Payment;
import com.kareem.fooddelivery.model.Restaurant;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.util.List;

public class CheckoutPane extends VBox {
    private final AppNavigator navigator;
    private Label statusLabel;
    private Long orderId;
    private VBox summaryCard;
    private Label totalValue;
    // Coordinate fields for customer location (Issue 02)
    private TextField latField;
    private TextField lonField;

    // Checkout state machine (Issue 03)
    private enum CheckoutState {
        NO_ORDER,
        ORDER_CREATED,
        BILL_PENDING,
        CHECKOUT_COMPLETED
    }

    private CheckoutState state = CheckoutState.NO_ORDER;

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
                AppContext.INSTANCE.deliveryContactNumber = phone;
                Restaurant restaurant = null;
                try {
                    restaurant = AppContext.INSTANCE.restaurantService.getById(AppContext.INSTANCE.selectedRestaurantId);
                } catch (Exception ignored) {
                }
                // Issue 02: Do NOT use restaurant coordinates for customer address
                // Restaurant coordinates are not customer coordinates
                Address addr;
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
        getChildren().add(latField);

        Label lonLabel = new Label(I18n.t("address.lon"));
        lonLabel.getStyleClass().add("muted");
        getChildren().add(lonLabel);

        lonField = new TextField();
        lonField.setPromptText(I18n.t("address.lon"));
        lonField.getStyleClass().add("input");
        getChildren().add(lonField);

        Button placeBtn = new Button(I18n.t("order.place"));
        placeBtn.getStyleClass().add("primary-button");
        placeBtn.setMaxWidth(Double.MAX_VALUE);
        statusLabel = new Label();
        statusLabel.setWrapText(true);
        statusLabel.getStyleClass().add("muted");

        placeBtn.setOnAction(e -> {
            if (AppContext.INSTANCE.basket.isEmpty()) {
                statusLabel.setText(I18n.t("basket.empty"));
                statusLabel.getStyleClass().setAll("error-label");
                return;
            }
            try {
                // Issue 03: Check checkout state before placing order
                if (state == CheckoutState.CHECKOUT_COMPLETED || state == CheckoutState.ORDER_CREATED) {
                    // Use existing order - don't create a new one
                    statusLabel.setText(I18n.t("order.retry") + " #" + orderId);
                    return;
                }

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
                Address addr = AppContext.INSTANCE.deliveryAddress;
                if (addr == null || !addr.getStreet().equals(st) || !addr.getCity().equals(ci)) {
                    Restaurant restaurant = null;
                    try {
                        restaurant = AppContext.INSTANCE.restaurantService.getById(AppContext.INSTANCE.selectedRestaurantId);
                    } catch (Exception ignored) {
                    }
                    // Issue 02: Do NOT use restaurant coordinates for customer address
                // Restaurant coordinates are not customer coordinates
                addr = new Address(st, ci, 0.0, 0.0);
                    AppContext.INSTANCE.deliveryAddress = addr;
                }

                Long customerId = AppContext.INSTANCE.currentUser.getId();
                Long restaurantId = AppContext.INSTANCE.selectedRestaurantId;
                if (restaurantId == null) {
                    throw new IllegalStateException(I18n.t("restaurants.empty"));
                }
                List<OrderItemRequest> basket = List.copyOf(AppContext.INSTANCE.basket);

                // Issue 03: Set state to ORDER_CREATED - order was successfully placed
                state = CheckoutState.ORDER_CREATED;
                this.orderId = orderId;
                AppContext.INSTANCE.currentOrderId = orderId;
                navigator.refreshNavigation();

                // Issue 03: Do NOT clear basket before ensuring successful bill calculation
                // Keep the order and address for potential retry

                // Try to calculate bill - if it fails, we still keep the order
                try {
                    Bill bill = AppContext.INSTANCE.billing.calculateBill(orderId);
                    state = CheckoutState.CHECKOUT_COMPLETED;
                    AppContext.INSTANCE.basket.clear();
                    this.orderId = orderId;
                    statusLabel.setText(I18n.t("order.created") + " #" + orderId);
                    statusLabel.getStyleClass().setAll("success-label");
                    showBillBreakdown(bill);
                    showPaymentSection(orderId, bill.getFinalTotal());
                } catch (Exception billEx) {
                    // Bill calculation failed but order was created successfully
                    // Issue 03: Keep the order and state, don't clear basket completely
                    // Show message that order created but billing needs attention
                    state = CheckoutState.BILL_PENDING;
                    this.orderId = orderId;
                    statusLabel.setText(I18n.t("order.created") + " #" + orderId + ". " + I18n.t("billing.pending"));
                    statusLabel.getStyleClass().setAll("warning-label");
                    showBillBreakdown(null);
                    showPaymentSection(orderId, null);
                }
            } catch (Exception ex) {
                statusLabel.setText(I18n.t("error.generic") + ": " + ex.getMessage());
                statusLabel.getStyleClass().setAll("error-label");
            }
        });

        getChildren().addAll(placeBtn, statusLabel);
    }

    private void showBillBreakdown(Bill bill) {
        VBox billCard = new VBox(6);
        billCard.getStyleClass().add("card");
        billCard.setPadding(new Insets(14));
        billCard.getChildren().addAll(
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
        // Remove existing payment section if present
        getChildren().removeIf(node -> node instanceof VBox && ((VBox) node).getStyleClass().contains("payment-section"));

        Label payHeading = new Label(I18n.t("payment.heading"));
        payHeading.getStyleClass().add("subheading");
        getChildren().add(payHeading);

        // Issue 04: Check if payment was already processed
        boolean paymentProcessed = isPaymentProcessed(oid);

        TextField amount = new TextField(due != null ? due.toPlainString() : "");
        amount.setPromptText(I18n.t("payment.amount"));
        amount.getStyleClass().add("input");
        getChildren().add(amount);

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
                BigDecimal amt = new BigDecimal(amount.getText().trim());
                Payment payment = AppContext.INSTANCE.paymentService.payCash(oid, amt);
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

        getChildren().addAll(payBtn, payStatus, statusBtn);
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

        Label summaryTitle = new Label(I18n.t("checkout.summary"));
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

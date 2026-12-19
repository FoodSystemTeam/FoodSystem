package com.kareem.fooddelivery.ui;

import com.kareem.fooddelivery.model.Order;
import com.kareem.fooddelivery.model.OrderStatus;
import com.kareem.fooddelivery.model.User;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.List;

/** Displays orders and manager actions for processing them. */
public class ManagerOrdersPane extends VBox {
    private final AppNavigator navigator;

    /**
     * Creates the manager-order list.
     *
     * @param navigator navigation handler for order actions
     * @throws com.kareem.fooddelivery.exception.AuthorizationException if there is no manager session
     */
    public ManagerOrdersPane(AppNavigator navigator) {
        RoleGuard.requireManager();
        this.navigator = navigator;
        setSpacing(18);
        setPadding(new Insets(8));

        Label heading = new Label(I18n.t("orders.manageHeading"));
        heading.getStyleClass().add("heading");
        Label subtitle = new Label(I18n.t("orders.manageSubtitle"));
        subtitle.getStyleClass().add("muted");
        subtitle.setWrapText(true);
        getChildren().addAll(heading, subtitle);

        List<Order> orders = AppContext.INSTANCE.orders.findAll();
        if (orders.isEmpty()) {
            Label empty = new Label(I18n.t("orders.empty"));
            empty.getStyleClass().add("empty-state");
            getChildren().add(empty);
            return;
        }

        for (Order order : orders) {
            getChildren().add(createCard(order));
        }
    }

    private VBox createCard(Order order) {
        VBox card = new VBox(8);
        card.getStyleClass().add("elevated-card");
        card.setPadding(new Insets(14));

        HBox row = new HBox(8);
        Label idLabel = new Label(I18n.t("order.id") + " #" + order.getId());
        idLabel.getStyleClass().add("subheading");
        idLabel.setWrapText(true);
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        Label statusPill = new Label(I18n.t("status." + order.getStatus().name()));
        statusPill.getStyleClass().addAll("status-pill", statusClass(order.getStatus()));
        row.getChildren().addAll(idLabel, sp, statusPill);
        card.getChildren().add(row);

        String customerName = AppContext.INSTANCE.users.findById(order.getCustomerId())
                .map(User::getFullName).orElse("#" + order.getCustomerId());
        Label cust = new Label(I18n.t("order.customer") + ": " + customerName);
        cust.getStyleClass().add("muted");
        cust.setWrapText(true);
        card.getChildren().add(cust);

        Label total = new Label(I18n.t("order.total") + ": " + order.getTotal());
        total.getStyleClass().add("muted");
        total.setWrapText(true);
        card.getChildren().add(total);

        // Items
        StringBuilder itemsText = new StringBuilder();
        for (com.kareem.fooddelivery.model.OrderItem it : order.getItems()) {
            if (itemsText.length() > 0) itemsText.append(", ");
            itemsText.append(it.getQuantity()).append("x ").append(it.getName());
        }
        Label itemsLabel = new Label(I18n.t("order.items") + ": " + itemsText);
        itemsLabel.getStyleClass().add("muted");
        itemsLabel.setWrapText(true);
        card.getChildren().add(itemsLabel);

        // Delivery address
        if (order.getDeliveryAddress() != null) {
            com.kareem.fooddelivery.model.Address a = order.getDeliveryAddress();
            Label addr = new Label(I18n.t("order.deliveryAddress") + ": " + a.getStreet() + ", " + a.getCity()
                    + " (" + a.getLatitude() + ", " + a.getLongitude() + ")");
            addr.getStyleClass().add("muted");
            addr.setWrapText(true);
            card.getChildren().add(addr);
        }

        boolean paid = AppContext.INSTANCE.paymentService.isPaid(order.getId());
        Label pay = new Label(I18n.t("payment.status") + ": " + (paid ? I18n.t("payment.paid") : I18n.t("payment.unpaid")));
        pay.getStyleClass().add(paid ? "success-label" : "error-label");
        card.getChildren().add(pay);

        if (order.getDriverId() != null) {
            com.kareem.fooddelivery.model.Driver d = AppContext.INSTANCE.drivers.findById(order.getDriverId()).orElse(null);
            String drvText = d != null ? d.getName() + " (" + d.getLatitude() + ", " + d.getLongitude() + ")" : "#" + order.getDriverId();
            Label drv = new Label(I18n.t("order.driver") + ": " + drvText);
            drv.getStyleClass().add("muted");
            card.getChildren().add(drv);
        }

        Button manageBtn = new Button(I18n.t("order.manage"));
        manageBtn.getStyleClass().add("primary-button");
        manageBtn.setOnAction(e -> {
            AppContext.INSTANCE.currentOrderId = order.getId();
            navigator.showOrderStatus(order.getId());
        });
        card.getChildren().add(manageBtn);
        return card;
    }

    private String statusClass(OrderStatus status) {
        switch (status) {
            case PENDING: return "status-pending";
            case CONFIRMED: return "status-confirmed";
            case PREPARING: return "status-preparing";
            case READY: return "status-ready";
            case OUT_FOR_DELIVERY: return "status-delivery";
            case DELIVERED: return "status-done";
            case CANCELLED: return "status-cancelled";
            default: return "status-pending";
        }
    }
}
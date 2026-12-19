package com.kareem.fooddelivery.ui;

import com.kareem.fooddelivery.model.Order;
import com.kareem.fooddelivery.model.OrderStatus;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.stream.Collectors;

/** Displays orders belonging to the signed-in customer. */
public class CustomerOrdersPane extends VBox {
    private final AppNavigator navigator;

    /**
     * Creates the customer-order list.
     *
     * @param navigator navigation handler for order actions
     * @throws com.kareem.fooddelivery.exception.AuthorizationException if there is no customer session
     */
    public CustomerOrdersPane(AppNavigator navigator) {
        RoleGuard.requireCustomer();
        this.navigator = navigator;
        setSpacing(18);
        setPadding(new Insets(8));

        Label heading = new Label(I18n.t("orders.myHeading"));
        heading.getStyleClass().add("heading");
        Label subtitle = new Label(I18n.t("orders.mySubtitle"));
        subtitle.getStyleClass().add("muted");
        subtitle.setWrapText(true);
        getChildren().addAll(heading, subtitle);

        Long customerId = AppContext.INSTANCE.currentUser.getId();
        List<Order> myOrders = AppContext.INSTANCE.orders.findAll().stream()
                .filter(o -> customerId.equals(o.getCustomerId()))
                .collect(Collectors.toList());

        if (myOrders.isEmpty()) {
            Label empty = new Label(I18n.t("orders.empty"));
            empty.getStyleClass().add("empty-state");
            getChildren().add(empty);
            return;
        }

        for (Order order : myOrders) {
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

        Label total = new Label(I18n.t("order.total") + ": " + order.getTotal());
        total.getStyleClass().add("muted");
        total.setWrapText(true);
        card.getChildren().add(total);

        if (order.getBill() != null) {
            Label bill = new Label(I18n.t("bill.total") + ": " + order.getBill().getFinalTotal());
            bill.getStyleClass().add("muted");
            card.getChildren().add(bill);
        }

        boolean paid = AppContext.INSTANCE.paymentService.isPaid(order.getId());
        Label pay = new Label(I18n.t("payment.status") + ": " + (paid ? I18n.t("payment.paid") : I18n.t("payment.unpaid")));
        pay.getStyleClass().add(paid ? "success-label" : "error-label");
        card.getChildren().add(pay);

        HBox actions = new HBox(10);
        Button viewBtn = new Button(I18n.t("order.viewStatus"));
        viewBtn.getStyleClass().add("primary-button");
        viewBtn.setOnAction(e -> {
            AppContext.INSTANCE.currentOrderId = order.getId();
            navigator.showOrderStatus(order.getId());
        });
        actions.getChildren().add(viewBtn);
        card.getChildren().add(actions);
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
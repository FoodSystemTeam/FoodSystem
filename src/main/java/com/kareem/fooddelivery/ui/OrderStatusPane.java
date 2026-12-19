package com.kareem.fooddelivery.ui;

import com.kareem.fooddelivery.exception.DriverNotAssignedException;
import com.kareem.fooddelivery.model.Order;
import com.kareem.fooddelivery.model.OrderStatus;
import com.kareem.fooddelivery.strategy.driver.NearestDriverStrategy;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

public class OrderStatusPane extends VBox {
    private final AppNavigator navigator;
    private final Long orderId;

    public OrderStatusPane(AppNavigator navigator, Long orderId) {
        if (AppContext.INSTANCE.currentUser == null || (AppContext.INSTANCE.currentUser.getRole() != com.kareem.fooddelivery.model.Role.CUSTOMER && AppContext.INSTANCE.currentUser.getRole() != com.kareem.fooddelivery.model.Role.MANAGER)) {
            throw new com.kareem.fooddelivery.exception.AuthorizationException("Access denied");
        }
        this.navigator = navigator;
        this.orderId = orderId;
        setSpacing(18);
        setPadding(new Insets(8));
        refresh();
    }

    private void refresh() {
        getChildren().clear();

        Label heading = new Label(I18n.t("order.statusHeading"));
        heading.getStyleClass().add("heading");
        getChildren().add(heading);

        try {
            Order order = AppContext.INSTANCE.orderService.getOrder(orderId);

            VBox summaryCard = new VBox(10);
            summaryCard.getStyleClass().add("elevated-card");
            summaryCard.setPadding(new Insets(18));

            HBox idRow = new HBox(8);
            Label idLabel = new Label(I18n.t("order.id") + " #" + order.getId());
            idLabel.getStyleClass().add("subheading");
            Region sp = new Region();
            HBox.setHgrow(sp, Priority.ALWAYS);
            Label statusPill = new Label(I18n.t("status." + order.getStatus().name()));
            statusPill.getStyleClass().addAll("status-pill", statusClass(order.getStatus()));
            idRow.getChildren().addAll(idLabel, sp, statusPill);
            summaryCard.getChildren().add(idRow);

            Label totalLabel = new Label(I18n.t("order.total") + ": " + order.getTotal());
            totalLabel.getStyleClass().add("muted");
            summaryCard.getChildren().add(totalLabel);

            if (order.getDeliveryAddress() != null) {
                com.kareem.fooddelivery.model.Address a = order.getDeliveryAddress();
                Label addrLabel = new Label(I18n.t("order.deliveryAddress") + ": " + a.getStreet() + ", " + a.getCity()
                        + " (" + a.getLatitude() + ", " + a.getLongitude() + ")");
                addrLabel.getStyleClass().add("muted");
                addrLabel.setWrapText(true);
                summaryCard.getChildren().add(addrLabel);
                if (AppContext.INSTANCE.deliveryContactNumber != null && !AppContext.INSTANCE.deliveryContactNumber.isBlank()) {
                    Label contactLabel = new Label(I18n.t("address.contact") + ": " + AppContext.INSTANCE.deliveryContactNumber);
                    contactLabel.getStyleClass().add("muted");
                    contactLabel.setWrapText(true);
                    summaryCard.getChildren().add(contactLabel);
                }
            }

            if (order.getDriverId() != null) {
                com.kareem.fooddelivery.model.Driver d = AppContext.INSTANCE.drivers.findById(order.getDriverId()).orElse(null);
                String drvText = d != null ? d.getName() + " (" + d.getLatitude() + ", " + d.getLongitude() + ")" : "#" + order.getDriverId();
                Label driverLabel = new Label(I18n.t("order.driver") + ": " + drvText);
                driverLabel.getStyleClass().add("muted");
                summaryCard.getChildren().add(driverLabel);
            }

            boolean paid = AppContext.INSTANCE.paymentService.isPaid(orderId);
            Label payLabel = new Label(I18n.t("payment.status") + ": " + (paid ? I18n.t("payment.paid") : I18n.t("payment.unpaid")));
            payLabel.getStyleClass().add(paid ? "success-label" : "error-label");
            summaryCard.getChildren().add(payLabel);

            getChildren().add(summaryCard);

            // Progression stepper
            VBox progressCard = new VBox(8);
            progressCard.getStyleClass().add("card");
            progressCard.setPadding(new Insets(16));
            Label progressTitle = new Label(I18n.t("order.progress"));
            progressTitle.getStyleClass().add("subheading");
            progressCard.getChildren().add(progressTitle);

            FlowPane stepper = new FlowPane(6, 6);
            stepper.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
            stepper.setNodeOrientation(I18n.isRtl() ? javafx.geometry.NodeOrientation.RIGHT_TO_LEFT : javafx.geometry.NodeOrientation.LEFT_TO_RIGHT);
            for (OrderStatus st : new OrderStatus[]{OrderStatus.PENDING, OrderStatus.CONFIRMED, OrderStatus.PREPARING, OrderStatus.READY, OrderStatus.OUT_FOR_DELIVERY, OrderStatus.DELIVERED}) {
                Label step = new Label(I18n.t("status." + st.name()));
                step.getStyleClass().add("badge");
                step.setWrapText(true);
                if (st == order.getStatus()) {
                    step.getStyleClass().add("badge-primary");
                }
                stepper.getChildren().add(step);
            }
            progressCard.getChildren().add(stepper);
            getChildren().add(progressCard);

            // Driver assignment (manager only)
            boolean isManager = AppContext.INSTANCE.currentUser != null
                    && AppContext.INSTANCE.currentUser.getRole() == com.kareem.fooddelivery.model.Role.MANAGER;
            if (isManager && order.getDriverId() == null && !order.getStatus().isFinal()) {
                Button assignBtn = new Button(I18n.t("order.assignDriver"));
                assignBtn.getStyleClass().add("secondary-button");
                assignBtn.setOnAction(e -> {
                    try {
                        AppContext.INSTANCE.assignment.assignDriver(orderId, new NearestDriverStrategy());
                        refresh();
                    } catch (Exception ex) {
                        showError(ex);
                    }
                });
                getChildren().add(assignBtn);
            }

            // Transition buttons (manager only)
            if (isManager) {
            OrderStatus current = order.getStatus();
            if (current == OrderStatus.PENDING) {
                addButton(I18n.t("order.confirm"), OrderStatus.CONFIRMED);
            }
            if (current == OrderStatus.CONFIRMED) {
                addButton(I18n.t("order.prepare"), OrderStatus.PREPARING);
            }
            if (current == OrderStatus.PREPARING) {
                addButton(I18n.t("order.ready"), OrderStatus.READY);
            }
            if (current == OrderStatus.READY) {
                addButton(I18n.t("order.outForDelivery"), OrderStatus.OUT_FOR_DELIVERY);
            }
            if (current == OrderStatus.OUT_FOR_DELIVERY) {
                addButton(I18n.t("order.delivered"), OrderStatus.DELIVERED);
            }
            if (current.isCancellable()) {
                Button cancelBtn = new Button(I18n.t("order.cancel"));
                cancelBtn.getStyleClass().add("ghost-button");
                cancelBtn.setOnAction(e -> {
                    try {
                        AppContext.INSTANCE.orderService.cancelOrder(orderId);
                        refresh();
                    } catch (Exception ex) {
                        showError(ex);
                    }
                });
                getChildren().add(cancelBtn);
            }
            }

            Button backBtn = new Button(I18n.t("back"));
            backBtn.getStyleClass().add("secondary-button");
            backBtn.setOnAction(e -> navigator.showOrders());
            getChildren().add(backBtn);

        } catch (Exception ex) {
            showError(ex);
        }
    }

    private void addButton(String text, OrderStatus next) {
        Button btn = new Button(text);
        btn.getStyleClass().add("primary-button");
        btn.setMaxWidth(Double.MAX_VALUE);
        btn.setOnAction(e -> {
            try {
                AppContext.INSTANCE.statusService.updateStatus(orderId, next);
                refresh();
            } catch (Exception ex) {
                if (next == OrderStatus.OUT_FOR_DELIVERY && ex instanceof DriverNotAssignedException) {
                    Label err = new Label(I18n.t("order.dispatchNeedsDriver"));
                    err.getStyleClass().add("error-label");
                    err.setWrapText(true);
                    getChildren().add(err);
                } else {
                    showError(ex);
                }
            }
        });
        getChildren().add(btn);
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

    private void showError(Exception ex) {
        Label err = new Label(I18n.t("error.generic") + ": " + ex.getMessage());
        err.getStyleClass().add("error-label");
        err.setWrapText(true);
        getChildren().add(err);
    }
}

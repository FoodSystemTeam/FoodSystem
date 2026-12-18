package com.kareem.fooddelivery.ui;

import com.kareem.fooddelivery.dto.OrderItemRequest;
import com.kareem.fooddelivery.model.MenuItem;
import com.kareem.fooddelivery.model.Restaurant;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import com.kareem.fooddelivery.ui.QuantitySelector;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.util.Objects;
import java.util.List;

public class RestaurantMenuPane extends VBox {
    private Label basketInfo;
    private final AppNavigator navigator;

    public RestaurantMenuPane(AppNavigator navigator, Long restaurantId) {
        RoleGuard.requireCustomer();
        this.navigator = navigator;
        setSpacing(18);
        setPadding(new Insets(8));

        try {
            Restaurant restaurant = AppContext.INSTANCE.restaurantService.getById(restaurantId);

            HBox header = new HBox(12);
            header.setAlignment(Pos.CENTER_LEFT);
            Label heading = new Label(restaurant.getName());
            heading.getStyleClass().add("heading");
            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);
            Label meta = new Label(I18n.t("restaurant.radius") + ": " + restaurant.getDeliveryRadiusKm() + " km");
            meta.getStyleClass().add("muted");
            header.getChildren().addAll(heading, spacer, meta);
            getChildren().add(header);

            List<MenuItem> items = AppContext.INSTANCE.menuService.getAvailableMenu(restaurantId);
            if (items.isEmpty()) {
                Label empty = new Label(I18n.t("menu.empty"));
                empty.getStyleClass().add("muted");
                getChildren().add(empty);
            } else {
                VBox list = new VBox(12);
                for (MenuItem item : items) {
                    list.getChildren().add(createItemCard(item));
                }
                getChildren().add(list);
            }

            VBox basketCard = new VBox(10);
            basketCard.getStyleClass().add("elevated-card");
            basketCard.setPadding(new Insets(18));
            Label basketTitle = new Label(I18n.t("basket.title"));
            basketTitle.getStyleClass().add("subheading");
            basketInfo = new Label(basketSummaryText());
            basketInfo.getStyleClass().add("muted");
            basketInfo.setWrapText(true);
            basketCard.getChildren().addAll(basketTitle, basketInfo);
            getChildren().add(basketCard);

            HBox actions = new HBox(10);
            Button checkoutBtn = new Button(I18n.t("basket.checkout"));
            checkoutBtn.getStyleClass().add("primary-button");
            checkoutBtn.setOnAction(e -> navigator.showCheckout());

            Button backBtn = new Button(I18n.t("back"));
            backBtn.getStyleClass().add("secondary-button");
            backBtn.setOnAction(e -> navigator.showRestaurants());

            actions.getChildren().addAll(checkoutBtn, backBtn);
            getChildren().add(actions);

        } catch (Exception ex) {
            Label err = new Label(I18n.t("error.generic") + ": " + ex.getMessage());
            err.getStyleClass().add("error-label");
            getChildren().add(err);
        }
    }

    private VBox createItemCard(MenuItem item) {
        VBox card = new VBox(8);
        card.getStyleClass().add("card");
        card.setPadding(new Insets(14));

        HBox row = new HBox(14);
        row.setAlignment(Pos.CENTER_LEFT);

        StackPane imageBox = createImageContainer(item.getId(), 72, 72);
        imageBox.getStyleClass().add("food-placeholder");

        VBox info = new VBox(4);
        HBox.setHgrow(info, Priority.ALWAYS);
        Label name = new Label(item.getName());
        name.getStyleClass().add("subheading");
        name.setStyle("-fx-font-size: 16px;");
        name.setWrapText(true);
        Label price = new Label(item.getPrice().toPlainString());
        price.getStyleClass().add("muted");
        info.getChildren().addAll(name, price);

        QuantitySelector qty = new QuantitySelector(1, 20, 1);
        qty.setMinWidth(96);

        Button addBtn = new Button(I18n.t("menu.add"));
        addBtn.getStyleClass().add("primary-button");
        addBtn.setMinWidth(84);
        addBtn.setOnAction(e -> {
            AppContext context = AppContext.INSTANCE;
            if (!context.basket.isEmpty()
                    && !Objects.equals(context.selectedRestaurantId, item.getRestaurantId())) {
                basketInfo.setText(I18n.t("basket.singleRestaurant"));
                basketInfo.getStyleClass().setAll("error-label");
                return;
            }
            if (context.basket.isEmpty()) {
                context.selectedRestaurantId = item.getRestaurantId();
            }
            int q = qty.getValue();
            context.basket.add(new OrderItemRequest(item.getId(), q));
            if (basketInfo != null) {
                basketInfo.setText(basketSummaryText());
                basketInfo.getStyleClass().setAll("muted");
            }
            addBtn.setText(I18n.t("menu.add"));
        });

        row.getChildren().addAll(imageBox, info, qty, addBtn);
        card.getChildren().add(row);
        return card;
    }

    private StackPane createImageContainer(Long itemId, double w, double h) {
        StackPane pane = new StackPane();
        pane.setPrefSize(w, h);
        pane.setMinSize(w, h);
        Label fallback = new Label("🍽");
        fallback.setStyle("-fx-font-size: 24px; -fx-text-fill: #FF5A52;");
        pane.getChildren().add(fallback);
        try {
            Image img = new Image(getClass().getResourceAsStream("/images/menu-" + itemId + ".jpg"));
            if (img != null && !img.isError()) {
                ImageView iv = new ImageView(img);
                iv.setPreserveRatio(false);
                iv.setFitWidth(w);
                iv.setFitHeight(h);
                pane.getChildren().setAll(iv);
            }
        } catch (Exception ignored) { }
        return pane;
    }

    private String basketSummaryText() {
        int lines = AppContext.INSTANCE.basket.size();
        int qty = AppContext.INSTANCE.basket.stream().mapToInt(OrderItemRequest::getQuantity).sum();
        if (lines == 0) {
            return I18n.t("basket.empty");
        }
        return I18n.t("basket.lines") + ": " + lines + "  |  " +
                I18n.t("basket.quantity") + ": " + qty;
    }
}

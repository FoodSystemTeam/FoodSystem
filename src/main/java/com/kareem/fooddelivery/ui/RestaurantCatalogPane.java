package com.kareem.fooddelivery.ui;

import com.kareem.fooddelivery.model.Restaurant;
import javafx.beans.binding.Bindings;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/** Displays, searches, and filters the restaurant catalog for customers. */
public class RestaurantCatalogPane extends VBox {
    private final AppNavigator navigator;
    private List<Restaurant> allRestaurants = new ArrayList<>();
    private final FlowPane flow = new FlowPane();
    private String activeChip = "all";
    private final TextField search = new TextField();

    /**
     * Creates the restaurant catalog.
     *
     * @param navigator navigation handler used to open a restaurant
     * @throws com.kareem.fooddelivery.exception.AuthorizationException if there is no customer session
     */
    public RestaurantCatalogPane(AppNavigator navigator) {
        RoleGuard.requireCustomer();
        this.navigator = navigator;
        setSpacing(18);
        setPadding(new Insets(8));

        Label heading = new Label(I18n.t("restaurants.heading"));
        heading.getStyleClass().add("heading");
        Label subtitle = new Label(I18n.t("restaurants.subtitle"));
        subtitle.getStyleClass().add("muted");
        subtitle.setWrapText(true);
        getChildren().addAll(heading, subtitle);

        HBox searchBox = new HBox(8);
        searchBox.setAlignment(Pos.CENTER_LEFT);
        Label searchIcon = new Label("🔍");
        searchIcon.setStyle("-fx-font-size: 16px;");
        search.setPromptText(I18n.t("restaurants.search"));
        search.getStyleClass().add("search-field");
        HBox.setHgrow(search, Priority.ALWAYS);
        searchBox.getChildren().addAll(searchIcon, search);
        getChildren().add(searchBox);

        HBox chips = new HBox(10);
        Button allChip = createChip(I18n.t("restaurants.all"), "all", chips);
        Button openChip = createChip(I18n.t("restaurants.open"), "open", chips);
        chips.getChildren().addAll(allChip, openChip);
        getChildren().add(chips);

        flow.setHgap(18);
        flow.setVgap(18);
        flow.setAlignment(Pos.TOP_LEFT);
        flow.setMaxWidth(Double.MAX_VALUE);
        VBox.setVgrow(flow, Priority.ALWAYS);
        getChildren().add(flow);

        try {
            allRestaurants = AppContext.INSTANCE.restaurantService.getOpenRestaurants();
            render(filteredRestaurants());
            search.textProperty().addListener((obs, old, val) -> render(filteredRestaurants()));
            allChip.setOnAction(e -> { activeChip = "all"; updateChipStyles(chips); render(filteredRestaurants()); });
            openChip.setOnAction(e -> { activeChip = "open"; updateChipStyles(chips); render(filteredRestaurants()); });
        } catch (Exception ex) {
            Label err = new Label(I18n.t("error.generic") + ": " + ex.getMessage());
            err.getStyleClass().add("error-label");
            getChildren().add(err);
        }
    }

    private Button createChip(String text, String key, HBox parent) {
        Button chip = new Button(text);
        chip.getStyleClass().add("chip");
        if (key.equals(activeChip)) chip.getStyleClass().add("chip-active");
        return chip;
    }

    private void updateChipStyles(HBox parent) {
        for (javafx.scene.Node n : parent.getChildren()) {
            if (n instanceof Button) {
                ((Button) n).getStyleClass().remove("chip-active");
            }
        }
        for (javafx.scene.Node n : parent.getChildren()) {
            if (n instanceof Button) {
                Button b = (Button) n;
                // match by text? simpler: active chip is first for all, second for open
            }
        }
        // Determine which button corresponds to activeChip by index
        if (parent.getChildren().size() >= 2) {
            Button first = (Button) parent.getChildren().get(0);
            Button second = (Button) parent.getChildren().get(1);
            if ("all".equals(activeChip)) first.getStyleClass().add("chip-active");
            else second.getStyleClass().add("chip-active");
        }
    }

    private List<Restaurant> filteredRestaurants() {
        String q = search.getText() == null ? "" : search.getText().trim().toLowerCase(Locale.ROOT);
        return allRestaurants.stream()
                .filter(r -> q.isEmpty() || r.getName().toLowerCase(Locale.ROOT).contains(q))
                .filter(r -> "all".equals(activeChip) || r.isOpen())
                .collect(Collectors.toList());
    }

    private void render(List<Restaurant> restaurants) {
        flow.getChildren().clear();
        if (restaurants.isEmpty()) {
            Label empty = new Label(I18n.t("restaurants.empty"));
            empty.getStyleClass().add("empty-state");
            flow.getChildren().add(empty);
            return;
        }
        for (Restaurant r : restaurants) {
            flow.getChildren().add(createCard(r));
        }
        // responsive widths
        for (javafx.scene.Node n : flow.getChildren()) {
            if (n instanceof VBox) {
                VBox card = (VBox) n;
                card.prefWidthProperty().bind(Bindings.createDoubleBinding(() -> {
                    double w = flow.getWidth();
                    if (w <= 0) w = 600;
                    double gap = flow.getHgap();
                    int cols = 1;
                    if (w >= 980) cols = 3;
                    else if (w >= 620) cols = 2;
                    return Math.max(240, (w - gap * (cols - 1)) / cols);
                }, flow.widthProperty()));
            }
        }
    }

    private VBox createCard(Restaurant r) {
        VBox card = new VBox(8);
        card.getStyleClass().add("restaurant-card");
        card.setPadding(new Insets(0, 0, 16, 0));
        card.setMinWidth(260);

        StackPane imageBox = createImageContainer(r.getId(), 320, 170);
        imageBox.getStyleClass().add("restaurant-image");
        imageBox.setStyle("-fx-background-radius: 16 16 0 0;");

        VBox body = new VBox(6);
        body.setPadding(new Insets(14, 16, 0, 16));

        Label name = new Label(r.getName());
        name.getStyleClass().add("restaurant-name");

        Label details = new Label(I18n.t("restaurant.radius") + ": " + r.getDeliveryRadiusKm() + " km\n" +
                I18n.t("restaurant.minOrder") + ": " + r.getMinOrderValue());
        details.getStyleClass().add("muted");
        details.setWrapText(true);

        Button viewBtn = new Button(I18n.t("restaurant.viewMenu"));
        viewBtn.getStyleClass().add("primary-button");
        viewBtn.setMaxWidth(Double.MAX_VALUE);
        viewBtn.setOnAction(e -> navigator.showMenu(r.getId()));

        body.getChildren().addAll(name, details, viewBtn);
        card.getChildren().addAll(imageBox, body);
        return card;
    }

    private StackPane createImageContainer(Long restaurantId, double w, double h) {
        StackPane pane = new StackPane();
        pane.setPrefSize(w, h);
        pane.setMinSize(180, 120);
        Label fallback = new Label(I18n.t("image.unavailable"));
        fallback.getStyleClass().add("image-fallback");
        pane.getChildren().add(fallback);
        try {
            Image img = new Image(getClass().getResourceAsStream("/images/restaurant-" + restaurantId + ".jpg"));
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
}

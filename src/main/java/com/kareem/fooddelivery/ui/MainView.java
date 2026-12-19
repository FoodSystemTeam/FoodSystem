package com.kareem.fooddelivery.ui;

import com.kareem.fooddelivery.model.User;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/** Customer dashboard with navigation for restaurants, checkout, orders, and tracking. */
public class MainView implements AppNavigator {
    private final BorderPane root = new BorderPane();
    private final VBox content = new VBox();
    private final VBox sidebar = new VBox(8);
    private Button restaurantsNav;
    private Button ordersNav;
    private Button checkoutNav;
    private Button trackingNav;
    private String activeNav = "restaurants";

    /**
     * Builds the customer dashboard.
     *
     * @throws com.kareem.fooddelivery.exception.AuthorizationException if there is no customer session
     */
    public MainView() {
        RoleGuard.requireCustomer();
        root.getStyleClass().add("main-root");

        buildSidebar();
        root.setLeft(sidebar);

        HBox topBar = new HBox(12);
        topBar.getStyleClass().add("top-bar");
        topBar.setPadding(new Insets(16, 24, 16, 24));
        topBar.setAlignment(Pos.CENTER_LEFT);

        Label title = new Label(I18n.t("app.title"));
        title.getStyleClass().add("subheading");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        User user = AppContext.INSTANCE.currentUser;
        Label userInfo = new Label(user != null ? I18n.t("welcome") + ", " + user.getFullName() : "");
        userInfo.getStyleClass().add("muted");

        Button langBtn = new Button(I18n.t("lang.switch"));
        langBtn.getStyleClass().add("ghost-button");
        langBtn.setOnAction(e -> {
            I18n.setLanguage(I18n.current() == I18n.Language.EN ? I18n.Language.AR : I18n.Language.EN);
            FoodDeliveryApp.showMain();
        });

        Button logoutBtn = new Button(I18n.t("logout"));
        logoutBtn.getStyleClass().add("ghost-button");
        logoutBtn.setOnAction(e -> {
            AppContext.INSTANCE.clearSession();
            FoodDeliveryApp.showLanding();
        });

        topBar.getChildren().addAll(title, spacer, userInfo, langBtn, logoutBtn);
        root.setTop(topBar);

        content.setSpacing(18);
        content.setPadding(new Insets(24));
        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background-color: transparent; -fx-background: transparent;");
        root.setCenter(scroll);

        updateNavStyles();
        showRestaurants();
    }

    private void buildSidebar() {
        sidebar.getStyleClass().add("sidebar");
        sidebar.setPadding(new Insets(24, 16, 24, 16));
        sidebar.setSpacing(6);
        sidebar.setMinWidth(160);
        sidebar.setPrefWidth(200);
        sidebar.setMaxWidth(260);

        VBox brandBox = SidebarBrand.create();

        restaurantsNav = createNavButton("🍽", I18n.t("nav.restaurants"), "restaurants", this::showRestaurants);
        ordersNav = createNavButton("📦", I18n.t("nav.myOrders"), "orders", this::showOrders);
        checkoutNav = createNavButton("🧾", I18n.t("nav.checkout"), "checkout", this::showCheckout);
        trackingNav = createNavButton("📍", I18n.t("nav.orderStatus"), "tracking", () -> {
            if (AppContext.INSTANCE.currentOrderId != null) {
                showOrderStatus(AppContext.INSTANCE.currentOrderId);
            }
        });

        sidebar.getChildren().addAll(brandBox, restaurantsNav, ordersNav, checkoutNav, trackingNav);
    }

    private Button createNavButton(String icon, String text, String key, Runnable action) {
        Button btn = new Button(text);
        btn.setGraphic(new Label(icon));
        btn.getStyleClass().add("nav-button");
        btn.setMaxWidth(Double.MAX_VALUE);
        btn.setOnAction(e -> {
            activeNav = key;
            updateNavStyles();
            action.run();
        });
        return btn;
    }

    private void updateNavStyles() {
        for (Button b : new Button[]{restaurantsNav, ordersNav, checkoutNav, trackingNav}) {
            if (b == null) continue;
            b.getStyleClass().remove("nav-button-active");
        }
        Button active = "restaurants".equals(activeNav) ? restaurantsNav
                : "orders".equals(activeNav) ? ordersNav
                : "checkout".equals(activeNav) ? checkoutNav : trackingNav;
        if (active != null) active.getStyleClass().add("nav-button-active");

        if (trackingNav != null) {
            trackingNav.setDisable(AppContext.INSTANCE.currentOrderId == null);
        }
    }

    public void showOrders() {
        activeNav = "orders";
        updateNavStyles();
        content.getChildren().setAll(new CustomerOrdersPane(this));
    }

    public void showRestaurants() {
        activeNav = "restaurants";
        updateNavStyles();
        content.getChildren().setAll(new RestaurantCatalogPane(this));
    }

    public void showMenu(Long restaurantId) {
        content.getChildren().setAll(new RestaurantMenuPane(this, restaurantId));
    }

    public void showCheckout() {
        activeNav = "checkout";
        updateNavStyles();
        content.getChildren().setAll(new CheckoutPane(this));
    }

    public void showOrderStatus(Long orderId) {
        activeNav = "tracking";
        updateNavStyles();
        content.getChildren().setAll(new OrderStatusPane(this, orderId));
    }

    public void refreshNavigation() {
        updateNavStyles();
    }

    /** Returns the root layout for the customer dashboard.
     * @return dashboard root layout
     */
    public BorderPane getRoot() { return root; }
}

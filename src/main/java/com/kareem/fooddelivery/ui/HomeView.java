package com.kareem.fooddelivery.ui;

import com.kareem.fooddelivery.exception.AuthorizationException;
import com.kareem.fooddelivery.model.User;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

public class HomeView implements AppNavigator {
    private final BorderPane root = new BorderPane();
    private final VBox content = new VBox(8);

    public HomeView() {
        root.getStyleClass().add("main-root");
        root.setLeft(buildSidebar());
        root.setTop(buildTopBar());

        content.getStyleClass().add("dashboard-content");
        content.setPadding(new Insets(0, 16, 24, 16));

        content.getChildren().addAll(
                buildWelcomeSection(),
                new RestaurantCatalogPane(this)
        );

        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background-color: transparent; -fx-background: transparent;");
        root.setCenter(scroll);
    }

    private VBox buildSidebar() {
        VBox sidebar = new VBox(8);
        sidebar.getStyleClass().add("sidebar");
        sidebar.setPadding(new Insets(24, 16, 24, 16));
        sidebar.setMinWidth(180);
        sidebar.setPrefWidth(200);
        sidebar.setMaxWidth(260);

        sidebar.getChildren().add(SidebarBrand.create());

        Button homeBtn = createNavButton("🏠", I18n.t("home.eyebrow"), e -> showRestaurants());
        Button restaurantsBtn = createNavButton("🍽", I18n.t("nav.restaurants"), e -> showRestaurants());
        Button ordersBtn = createNavButton("📦", I18n.t("nav.myOrders"), e -> showOrders());
        Button profileBtn = createNavButton("👤", I18n.t("brand.title"), e -> showProfile());
        Button logoutBtn = createNavButton("🚪", I18n.t("logout"), e -> {
            AppContext.INSTANCE.clearSession();
            FoodDeliveryApp.showLanding();
        });

        sidebar.getChildren().addAll(homeBtn, restaurantsBtn, ordersBtn, profileBtn, logoutBtn);
        return sidebar;
    }

    private Button createNavButton(String icon, String text, javafx.event.EventHandler<javafx.event.ActionEvent> event) {
        Button btn = new Button(text);
        btn.setGraphic(new Label(icon));
        btn.getStyleClass().add("nav-button");
        btn.setMaxWidth(Double.MAX_VALUE);
        btn.setOnAction(event);
        return btn;
    }

    private HBox buildTopBar() {
        HBox topBar = new HBox(12);
        topBar.getStyleClass().add("top-bar");
        topBar.setPadding(new Insets(14, 24, 14, 24));
        topBar.setAlignment(Pos.CENTER_LEFT);

        Label title = new Label(I18n.t("app.title"));
        title.getStyleClass().add("brand-title");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        User user = AppContext.INSTANCE.currentUser;
        Label userInfo = new Label(user != null ? I18n.t("welcome") + ", " + user.getFullName() : "");
        userInfo.getStyleClass().add("muted");

        TextField search = new TextField();
        search.setPromptText(I18n.t("restaurants.search"));
        search.getStyleClass().add("search-field");

        Button langBtn = new Button(I18n.t("lang.switch"));
        langBtn.getStyleClass().add("ghost-button");
        langBtn.setOnAction(e -> {
            I18n.setLanguage(I18n.current() == I18n.Language.EN ? I18n.Language.AR : I18n.Language.EN);
            FoodDeliveryApp.showHome();
        });

        topBar.getChildren().addAll(title, spacer, userInfo, search, langBtn);
        return topBar;
    }

    private VBox buildWelcomeSection() {
        User user = AppContext.INSTANCE.currentUser;
        if (user == null) {
            throw new AuthorizationException("Authentication required");
        }
        Label welcome = new Label(I18n.t("welcome") + ", " + user.getFullName());
        welcome.getStyleClass().add("welcome-label");

        Label subtitle = new Label(I18n.t("home.description"));
        subtitle.getStyleClass().add("muted");
        subtitle.setWrapText(true);
        subtitle.setMaxWidth(600);

        return new VBox(8, welcome, subtitle);
    }

    @Override
    public void showRestaurants() {
        content.getChildren().setAll(
                buildWelcomeSection(),
                new RestaurantCatalogPane(this)
        );
    }

    @Override
    public void showMenu(Long restaurantId) {
        content.getChildren().setAll(new RestaurantMenuPane(this, restaurantId));
    }

    @Override
    public void showCheckout() {
        content.getChildren().setAll(new CheckoutPane(this));
    }

    @Override
    public void showOrderStatus(Long orderId) {
        content.getChildren().setAll(new OrderStatusPane(this, orderId));
    }

    @Override
    public void showOrders() {
        content.getChildren().setAll(new CustomerOrdersPane(this));
    }

    @Override
    public void refreshNavigation() {
        // No-op for HomeView
    }

    private void showProfile() {
        Label label = new Label(I18n.t("brand.title"));
        label.getStyleClass().add("subheading");
        label.setPadding(new Insets(20));
        content.getChildren().setAll(label);
    }

    public BorderPane getRoot() {
        return root;
    }
}


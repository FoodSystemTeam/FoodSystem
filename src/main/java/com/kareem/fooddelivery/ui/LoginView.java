package com.kareem.fooddelivery.ui;

import com.kareem.fooddelivery.exception.AuthenticationException;
import com.kareem.fooddelivery.model.User;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

public class LoginView {
    private final BorderPane root = new BorderPane();

    public LoginView() {
        root.getStyleClass().add("main-root");
        root.setLeft(buildSidebar());

        HBox topBar = new HBox();
        topBar.getStyleClass().add("top-bar");
        topBar.setPadding(new Insets(16, 24, 16, 24));
        topBar.setAlignment(Pos.CENTER_RIGHT);
        Button langBtn = new Button(I18n.t("lang.switch"));
        langBtn.getStyleClass().add("ghost-button");
        langBtn.setOnAction(e -> {
            I18n.setLanguage(I18n.current() == I18n.Language.EN ? I18n.Language.AR : I18n.Language.EN);
            FoodDeliveryApp.showLogin();
        });
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        topBar.getChildren().addAll(spacer, langBtn);
        root.setTop(topBar);

        VBox center = new VBox();
        center.setAlignment(Pos.CENTER);
        center.setPadding(new Insets(24));

        VBox formCard = new VBox(16);
        formCard.getStyleClass().add("elevated-card");
        formCard.setPadding(new Insets(40));
        formCard.setMaxWidth(440);
        formCard.setMinWidth(260);

        Label heading = new Label(I18n.t("login.heading"));
        heading.getStyleClass().add("heading");
        Label sub = new Label(I18n.t("login.sub"));
        sub.getStyleClass().add("muted");
        sub.setWrapText(true);

        // Role selector
        ToggleGroup roleGroup = new ToggleGroup();
        ToggleButton customerBtn = new ToggleButton(I18n.t("role.customer"));
        customerBtn.getStyleClass().add("role-toggle");
        customerBtn.setToggleGroup(roleGroup);
        customerBtn.setSelected(true);
        ToggleButton managerBtn = new ToggleButton(I18n.t("role.manager"));
        managerBtn.getStyleClass().add("role-toggle");
        managerBtn.setToggleGroup(roleGroup);
        HBox roleBox = new HBox(10, customerBtn, managerBtn);

        // Username
        HBox userRow = new HBox(8);
        userRow.setAlignment(Pos.CENTER_LEFT);
        Label userIcon = new Label("👤");
        userIcon.setStyle("-fx-font-size: 16px;");
        TextField username = new TextField();
        username.setPromptText(I18n.t("login.username"));
        username.getStyleClass().add("input");
        HBox.setHgrow(username, Priority.ALWAYS);
        userRow.getChildren().addAll(userIcon, username);

        // Password
        PasswordField password = new PasswordField();
        password.setPromptText(I18n.t("login.password"));
        password.getStyleClass().add("input");
        TextField passwordVisible = new TextField();
        passwordVisible.setPromptText(I18n.t("login.password"));
        passwordVisible.getStyleClass().add("input");
        passwordVisible.setManaged(false);
        passwordVisible.setVisible(false);
        password.textProperty().bindBidirectional(passwordVisible.textProperty());
        StackPane passwordStack = new StackPane(password, passwordVisible);
        HBox passwordRow = new HBox(8);
        passwordRow.setAlignment(Pos.CENTER_LEFT);
        Label passIcon = new Label("🔒");
        passIcon.setStyle("-fx-font-size: 16px;");
        Button toggleBtn = new Button(I18n.t("login.showPassword"));
        toggleBtn.getStyleClass().add("ghost-button");
        toggleBtn.setOnAction(e -> {
            boolean show = !passwordVisible.isVisible();
            passwordVisible.setVisible(show);
            passwordVisible.setManaged(show);
            password.setVisible(!show);
            password.setManaged(!show);
            toggleBtn.setText(show ? I18n.t("login.hidePassword") : I18n.t("login.showPassword"));
        });
        HBox.setHgrow(passwordStack, Priority.ALWAYS);
        passwordRow.getChildren().addAll(passIcon, passwordStack, toggleBtn);

        Label error = new Label();
        error.getStyleClass().add("error-label");
        error.setWrapText(true);
        error.setVisible(false);
        error.setManaged(false);
        error.setStyle("-fx-background-color: #FEE2E2; -fx-background-radius: 10; -fx-padding: 10 12 10 12;");

        Button loginBtn = new Button(I18n.t("login.button"));
        loginBtn.getStyleClass().add("primary-button");
        loginBtn.setMaxWidth(Double.MAX_VALUE);
        loginBtn.setOnAction(e -> {
            error.setVisible(false);
            error.setManaged(false);
            try {
                User user = AppContext.INSTANCE.auth.login(username.getText(), password.getText());
                AppContext.INSTANCE.clearSession();
                AppContext.INSTANCE.currentUser = user;
                FoodDeliveryApp.showMain();
            } catch (AuthenticationException ex) {
                error.setText(I18n.t("login.error"));
                error.setVisible(true);
                error.setManaged(true);
            }
        });

        Button backBtn = new Button(I18n.t("back"));
        backBtn.getStyleClass().add("secondary-button");
        backBtn.setMaxWidth(Double.MAX_VALUE);
        backBtn.setOnAction(e -> FoodDeliveryApp.showHome());

        formCard.getChildren().addAll(heading, sub, userRow, passwordRow, error, loginBtn, backBtn);
        center.getChildren().add(formCard);
        ScrollPane scroll = new ScrollPane(center);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background-color: transparent; -fx-background: transparent;");
        root.setCenter(scroll);
    }

    private VBox buildSidebar() {
        VBox sidebar = new VBox(8);
        sidebar.getStyleClass().add("sidebar");
        sidebar.setPadding(new Insets(24, 16, 24, 16));
        sidebar.setMinWidth(160);
        sidebar.setPrefWidth(200);
        sidebar.setMaxWidth(260);
        sidebar.getChildren().add(SidebarBrand.create());
        sidebar.getChildren().addAll(
                navButton("🏠", I18n.t("home.signIn"), true),
                navButton("🍽", I18n.t("nav.restaurants"), false),
                navButton("📦", I18n.t("nav.orderStatus"), false)
        );
        return sidebar;
    }

    private Button navButton(String icon, String text, boolean active) {
        Button btn = new Button(text);
        btn.setGraphic(new Label(icon));
        btn.getStyleClass().add("nav-button");
        if (active) btn.getStyleClass().add("nav-button-active");
        btn.setMaxWidth(Double.MAX_VALUE);
        btn.setDisable(!active);
        return btn;
    }

    public BorderPane getRoot() { return root; }
}

package com.kareem.fooddelivery.ui;

import com.kareem.fooddelivery.exception.AuthenticationException;
import com.kareem.fooddelivery.model.Role;
import com.kareem.fooddelivery.model.User;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.SVGPath;

public class LoginView {
    private final BorderPane root = new BorderPane();
    private String workspace = "customer";
    private Button signInBtnRef;
    private final String initialWorkspace; // null => generic sign-in with role selector

    public LoginView() { this(null); }

    public LoginView(String initialWorkspace) {
        this.initialWorkspace = initialWorkspace;
        if (initialWorkspace != null) {
            this.workspace = initialWorkspace;
        }
        root.getStyleClass().add("auth-split");

        // === Top area: language switch (preserved localization behavior) ===
        HBox topBar = new HBox();
        topBar.getStyleClass().add("top-bar");
        topBar.setPadding(new Insets(12, 24, 12, 24));
        topBar.setAlignment(I18n.isRtl() ? Pos.CENTER_LEFT : Pos.CENTER_RIGHT);
        Button langBtn = new Button(I18n.t("lang.switch"));
        langBtn.getStyleClass().add("ghost-button");
        langBtn.setOnAction(e -> {
            I18n.setLanguage(I18n.current() == I18n.Language.EN ? I18n.Language.AR : I18n.Language.EN);
            FoodDeliveryApp.showLogin();
        });
        Region topSpacer = new Region();
        HBox.setHgrow(topSpacer, Priority.ALWAYS);
        topBar.getChildren().addAll(topSpacer, langBtn);
        root.setTop(topBar);

        // === Split body: left branding panel + right authentication panel ===
        HBox split = new HBox();
        split.getStyleClass().add("split-body");

        VBox brandingPanel = buildBrandingPanel(root);
        VBox loginPanel = buildLoginPanel();
        HBox.setHgrow(loginPanel, Priority.ALWAYS);

        split.getChildren().addAll(brandingPanel, loginPanel);

        ScrollPane scroll = new ScrollPane(split);
        scroll.getStyleClass().add("split-scroll");
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scroll.setStyle("-fx-background-color: transparent;");
        root.setCenter(scroll);
    }

    /* ---------- LEFT PANEL: dark forest-green branding ---------- */
    private VBox buildBrandingPanel(BorderPane root) {
        VBox panel = new VBox(18);
        panel.getStyleClass().add("branding-panel");
        panel.setPadding(new Insets(44, 40, 44, 40));
        panel.setAlignment(Pos.TOP_LEFT);
        panel.setMinWidth(340);
        // Responsive split: branding ~40% of window width
        panel.prefWidthProperty().bind(root.widthProperty().multiply(0.40));

        // Logo (product name: Smart Food Delivery - never "Saffron")
        Label logo = new Label(I18n.t("brand.title"));
        logo.getStyleClass().add("brand-logo");

        // Brand headline
        Label headline = new Label(I18n.t("brand.title"));
        headline.getStyleClass().add("brand-headline");

        // Supporting description
        Label description = new Label(I18n.t("brand.subtitle"));
        description.getStyleClass().add("brand-description");
        description.setWrapText(true);

        // Flexible spacer pushes the food image + badges toward the bottom
        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        // Food photograph - actual asset from the application resources
        ImageView foodImage = new ImageView();
        java.io.InputStream foodStream = getClass().getResourceAsStream("/images/hero.jpg");
        Image foodImageSrc = foodStream != null ? new Image(foodStream) : null;
        foodImage.setImage(foodImageSrc);
        foodImage.setPreserveRatio(true);
        foodImage.getStyleClass().add("food-image");
        foodImage.fitWidthProperty().bind(panel.widthProperty().subtract(80));

        // Rounded corners for the food photograph
        Rectangle clip = new Rectangle();
        clip.setArcWidth(20);
        clip.setArcHeight(20);
        foodImage.setClip(clip);
        foodImage.fitWidthProperty().addListener((obs, oldW, newW) -> {
            if (foodImageSrc != null) {
                double w = newW.doubleValue();
                double h = foodImageSrc.getHeight() * (w / foodImageSrc.getWidth());
                clip.setWidth(w);
                clip.setHeight(h);
            }
        });

        // Supporting labels / badges
        HBox badges = new HBox(12);
        badges.getStyleClass().add("brand-badges");
        Label badge1 = new Label(I18n.t("brand.badgeTitle"));
        badge1.getStyleClass().add("brand-badge");
        Label badge2 = new Label(I18n.t("brand.sidebarTag"));
        badge2.getStyleClass().add("brand-badge");
        badges.getChildren().addAll(badge1, badge2);

        panel.getChildren().addAll(logo, headline, description, spacer, foodImage, badges);
        return panel;
    }

    /* ---------- RIGHT PANEL: authentication form ---------- */
    private VBox buildLoginPanel() {
        VBox panel = new VBox(10);
        panel.getStyleClass().add("login-panel");
        panel.setPadding(new Insets(40));
        panel.setAlignment(Pos.CENTER);

        VBox formCard = new VBox(20);
        formCard.getStyleClass().add("login-card");
        formCard.setPadding(new Insets(32, 40, 40, 40));
        formCard.setMaxWidth(440);
        formCard.setMinWidth(280);
        formCard.setAlignment(Pos.TOP_LEFT);

        Label heading = new Label(I18n.t("login.heading"));
        heading.getStyleClass().add("auth-heading");
        Label sub = new Label(I18n.t("login.sub"));
        sub.getStyleClass().add("auth-sub");
        sub.setWrapText(true);

        // === Workspace selector (Figma: 2006:72343) ===
        HBox workspaceSelector = new HBox(8);
        workspaceSelector.getStyleClass().add("workspace-selector");
        workspaceSelector.setAlignment(Pos.CENTER_LEFT);

        SVGPath userIcon = new SVGPath();
        userIcon.setContent("M9 9.75C11.0709 9.75 12.7496 8.07107 12.7496 6C12.7496 3.92893 11.0709 2.25 9 2.25C6.92914 2.25 5.25038 3.92893 5.25038 6C5.25038 8.07107 6.92914 9.75 9 9.75ZM9 9.75C10.5911 9.75 12.1171 10.3821 13.2422 11.5074C14.3673 12.6326 14.9994 14.1587 14.9994 15.75M9 9.75C7.40886 9.75 5.88289 10.3821 4.75778 11.5074C3.63268 12.6326 3.0006 14.1587 3.0006 15.75");
        userIcon.getStyleClass().add("workspace-icon");

        Button customerBtn = new Button(I18n.t("login.workspace.customer"));
        customerBtn.getStyleClass().addAll("workspace-btn", "workspace-btn-active");
        customerBtn.setGraphic(userIcon);
        customerBtn.setContentDisplay(javafx.scene.control.ContentDisplay.LEFT);

        SVGPath storeIcon = new SVGPath();
        storeIcon.setContent("M11.2501 15.7494V11.9994C11.2501 11.8005 11.1711 11.6097 11.0305 11.4691C10.8898 11.3284 10.699 11.2494 10.5001 11.2494H7.50013C7.30122 11.2494 7.11045 11.3284 6.9698 11.4691C6.82915 11.6097 6.75013 11.8005 6.75013 11.9994V15.7494M13.3306 7.7319C13.1742 7.58223 12.9662 7.49868 12.7497 7.49868C12.5333 7.49868 12.3252 7.58223 12.1688 7.7319C11.8201 8.06454 11.3567 8.25012 10.8747 8.25012C10.3928 8.25012 9.92934 8.06454 9.5806 7.7319C9.42429 7.58245 9.21636 7.49904 9.0001 7.49904C8.78384 7.49904 8.57591 7.58245 8.4196 7.7319C8.07082 8.06476 7.60722 8.25047 7.1251 8.25047C6.64297 8.25047 6.17938 8.06476 5.8306 7.7319C5.67425 7.58223 5.46616 7.49868 5.24972 7.49868C5.03328 7.49868 4.82519 7.58223 4.66885 7.7319C4.33198 8.05336 3.88755 8.23798 3.42207 8.24981C3.27943 8.25344 3.13793 8.24076 3.00013 8.21269M3.00013 8.21269C2.68824 8.14915 2.39524 8.00673 2.15058 7.79593C1.79781 7.49201 1.57074 7.0677 1.51359 6.60558C1.45643 6.14347 1.57326 5.67662 1.84135 5.2959L4.0081 2.1579C4.14558 1.95503 4.33067 1.78894 4.54718 1.67415C4.76369 1.55935 5.00503 1.49935 5.2501 1.4994H12.7501C12.9944 1.49931 13.2351 1.55891 13.4512 1.67302C13.6672 1.78713 13.8522 1.95229 13.9898 2.15415L16.1611 5.29815C16.4292 5.67917 16.5459 6.14638 16.4884 6.60873C16.4309 7.07108 16.2033 7.49546 15.85 7.79917C15.6051 8.00964 15.312 8.15171 15.0001 8.21492M3.00013 8.21269V8.21205M3.00013 8.21269V14.2495C3.00013 14.6474 3.15817 15.0289 3.43947 15.3102C3.72078 15.5915 4.10231 15.7495 4.50013 15.7495H13.5001C13.898 15.7495 14.2795 15.5915 14.5608 15.3102C14.8421 15.0289 15.0001 14.6474 15.0001 14.2495V8.21492M15.0001 8.21492C14.862 8.24292 14.7201 8.25544 14.5772 8.25158C14.1114 8.23901 13.667 8.05348 13.3306 7.73115M15.0001 8.21492V8.21205");
        storeIcon.getStyleClass().add("workspace-icon");

        Button managerBtn = new Button(I18n.t("login.workspace.manager"));
        managerBtn.getStyleClass().add("workspace-btn");
        managerBtn.setGraphic(storeIcon);
        managerBtn.setContentDisplay(javafx.scene.control.ContentDisplay.LEFT);

        customerBtn.setOnAction(e -> {
            workspace = "customer";
            updateWorkspaceButtons(customerBtn, managerBtn);
            updateSignInButton(signInBtnRef, workspace);
        });
        managerBtn.setOnAction(e -> {
            workspace = "manager";
            updateWorkspaceButtons(managerBtn, customerBtn);
            updateSignInButton(signInBtnRef, workspace);
        });

        workspaceSelector.getChildren().addAll(customerBtn, managerBtn);

        // === Email field ===
        VBox emailField = new VBox(7);
        emailField.getStyleClass().add("form-field");
        Label emailLabel = new Label(I18n.t("login.email.label"));
        emailLabel.getStyleClass().add("form-field-label");
        HBox emailInputRow = new HBox(10);
        emailInputRow.getStyleClass().add("input-row");
        emailInputRow.setAlignment(Pos.CENTER_LEFT);
        SVGPath mailIcon = new SVGPath();
        mailIcon.setContent("M16.5006 5.25038L9.75681 9.5452C9.52796 9.67809 9.26802 9.74809 9.00338 9.74809C8.73873 9.74809 8.47879 9.67809 8.24994 9.5452L1.4994 5.25038M16.5006 5.25038V4.50045C16.5006 3.67211 15.829 3.0006 15.0005 3.0006H2.99952C2.17103 3.0006 1.4994 3.67211 1.4994 4.50045V5.25038M16.5006 5.25038V13.4996C16.5006 14.3279 15.829 14.9994 15.0005 14.9994H2.99952C2.17103 14.9994 1.4994 14.3279 1.4994 13.4996V5.25038");
        mailIcon.getStyleClass().add("field-icon");
        TextField emailInput = new TextField();
        emailInput.setPromptText(I18n.t("login.email.placeholder"));
        emailInput.getStyleClass().add("input-email");
        HBox.setHgrow(emailInput, Priority.ALWAYS);
        emailInputRow.getChildren().addAll(mailIcon, emailInput);
        emailField.getChildren().addAll(emailLabel, emailInputRow);

        // === Password field (Figma: 2006:72355) ===
        VBox passwordField = new VBox(7);
        passwordField.getStyleClass().add("form-field");
        Label passwordLabel = new Label(I18n.t("login.password.label"));
        passwordLabel.getStyleClass().add("form-field-label");
        HBox passwordInputRow = new HBox(10);
        passwordInputRow.getStyleClass().add("input-row");
        passwordInputRow.setAlignment(Pos.CENTER_LEFT);
        SVGPath lockIcon = new SVGPath();
        lockIcon.setContent("M5.25 7.49988V5.2497C5.25 4.25506 5.64509 3.30116 6.34835 2.59784C7.05161 1.89452 8.00544 1.4994 9 1.4994C9.99456 1.4994 10.9484 1.89452 11.6517 2.59784C12.3549 3.30116 12.75 4.25506 12.75 5.2497V7.49988M5.25 7.49988H3.75C2.92157 7.49988 2.25 8.17151 2.25 9V15.0005C2.25 15.829 2.92157 16.5006 3.75 16.5006H14.25C15.0784 16.5006 15.75 15.829 15.75 15.0005V9C15.75 8.17151 15.0784 7.49988 14.25 7.49988H12.75M5.25 7.49988H12.75M9.75 12.0002C9.75 12.4145 9.41421 12.7503 9 12.7503C8.58579 12.7503 8.25 12.4145 8.25 12.0002C8.25 11.586 8.58579 11.2502 9 11.2502C9.41421 11.2502 9.75 11.586 9.75 12.0002Z");
        lockIcon.getStyleClass().add("field-icon");
        PasswordField password = new PasswordField();
        password.setPromptText(I18n.t("login.password"));
        password.getStyleClass().add("input-email");
        HBox.setHgrow(password, Priority.ALWAYS);
        passwordInputRow.getChildren().addAll(lockIcon, password);
        passwordField.getChildren().addAll(passwordLabel, passwordInputRow);

        // === Remember selection (Figma: 2006:72360) ===
        CheckBox rememberCheck = new CheckBox(I18n.t("login.remember"));
        rememberCheck.getStyleClass().add("remember-selection");

        Label error = new Label();
        error.getStyleClass().add("error-label");
        error.setWrapText(true);
        error.setVisible(false);
        error.setManaged(false);

        Button signInBtn = new Button();
        signInBtn.getStyleClass().add("signin-btn");
        signInBtn.setMaxWidth(Double.MAX_VALUE);
        SVGPath arrowIcon = new SVGPath();
        arrowIcon.setContent("M14,4L6,12L14,20");
        arrowIcon.getStyleClass().add("signin-icon");
        signInBtn.setGraphic(arrowIcon);
        signInBtn.setContentDisplay(javafx.scene.control.ContentDisplay.LEFT);
        updateSignInButton(signInBtn, workspace);

        signInBtn.setOnAction(e -> {
            error.setVisible(false);
            error.setManaged(false);
            AppContext.INSTANCE.clearSession();
            try {
                User user = AppContext.INSTANCE.auth.login(emailInput.getText(), password.getText());

                // Validate workspace selection matches authenticated user's role
                Role selectedRole = "manager".equals(workspace) ? Role.MANAGER : Role.CUSTOMER;
                if (user.getRole() != selectedRole) {
                    AppContext.INSTANCE.clearSession();
                    error.setText(I18n.t("login.error"));
                    error.setVisible(true);
                    error.setManaged(true);
                    return;
                }

                AppContext.INSTANCE.currentUser = user;
                FoodDeliveryApp.showMain();
            } catch (AuthenticationException ex) {
                AppContext.INSTANCE.clearSession();
                error.setText(I18n.t("login.error"));
                error.setVisible(true);
                error.setManaged(true);
            }
        });
        signInBtnRef = signInBtn;

        Button backBtn = new Button(I18n.t("back"));
        backBtn.getStyleClass().add("secondary-button");
        backBtn.setMaxWidth(Double.MAX_VALUE);
        backBtn.setOnAction(e -> FoodDeliveryApp.showHome());

        Region divider = new Region();
        divider.getStyleClass().add("login-divider");

        VBox managerGuidance = new VBox(8);
        managerGuidance.getStyleClass().add("manager-guidance");
        managerGuidance.setPadding(new Insets(18));
        Label guidanceTitle = new Label(I18n.t("login.manager.guidance.title"));
        guidanceTitle.getStyleClass().add("manager-guidance-title");
        Label guidanceText = new Label(I18n.t("login.manager.guidance.text"));
        guidanceText.getStyleClass().add("manager-guidance-text");
        guidanceText.setWrapText(true);
        Label guidanceLink = new Label(I18n.t("login.manager.guidance.link"));
        guidanceLink.getStyleClass().add("manager-guidance-link");
        guidanceLink.setOnMouseClicked(e -> {
            workspace = "manager";
            updateWorkspaceButtons(managerBtn, customerBtn);
            updateSignInButton(signInBtn, workspace);
        });
        managerGuidance.getChildren().addAll(guidanceTitle, guidanceText, guidanceLink);

        formCard.getChildren().addAll(
            heading, sub,
            workspaceSelector,
            emailField, passwordField,
            rememberCheck,
            error,
            signInBtn,
            backBtn,
            divider,
            managerGuidance
        );

        panel.getChildren().add(formCard);
        return panel;
    }

    private void updateWorkspaceButtons(Button active, Button inactive) {
        active.getStyleClass().add("workspace-btn-active");
        inactive.getStyleClass().remove("workspace-btn-active");
    }

    private void updateSignInButton(Button btn, String workspace) {
        if ("manager".equals(workspace)) {
            btn.setText(I18n.t("login.button.manager"));
        } else {
            btn.setText(I18n.t("login.button.customer"));
        }
    }

    public BorderPane getRoot() { return root; }
}

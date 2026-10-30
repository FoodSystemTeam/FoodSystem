package com.kareem.fooddelivery.ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

public class HomeView {
    private final BorderPane root = new BorderPane();

    public HomeView() {
        root.getStyleClass().add("main-root");
        root.setLeft(buildSidebar());

        VBox content = new VBox(32);
        content.setPadding(new Insets(40, 48, 40, 48));

        HBox hero = new HBox(40);
        hero.setAlignment(Pos.CENTER_LEFT);

        VBox heroText = new VBox(18);
        HBox.setHgrow(heroText, Priority.ALWAYS);
        Label eyebrow = new Label(I18n.t("home.eyebrow"));
        eyebrow.getStyleClass().add("eyebrow");
        javafx.scene.text.TextFlow headlineFlow = new javafx.scene.text.TextFlow();
        javafx.scene.text.Text headlinePart = new javafx.scene.text.Text(I18n.t("home.headline") + " ");
        headlinePart.getStyleClass().add("heading-xl");
        javafx.scene.text.Text headlineAccent = new javafx.scene.text.Text(I18n.t("home.headlineAccent"));
        headlineAccent.getStyleClass().add("heading-xl-accent");
        headlineFlow.getChildren().addAll(headlinePart, headlineAccent);
        headlineFlow.setMaxWidth(520);
        Label description = new Label(I18n.t("home.description"));
        description.getStyleClass().add("muted");
        description.setWrapText(true);
        description.setMaxWidth(520);
        Button signInBtn = new Button(I18n.t("home.signIn"));
        signInBtn.getStyleClass().add("primary-button");
        signInBtn.setOnAction(e -> FoodDeliveryApp.showLogin());
        heroText.getChildren().addAll(eyebrow, headlineFlow, description, signInBtn);

        StackPane heroImage = createImageContainer("/images/hero.jpg", 420, 320);
        heroImage.getStyleClass().add("hero-image");
        HBox.setHgrow(heroImage, Priority.SOMETIMES);
        hero.getChildren().addAll(heroText, heroImage);

        HBox benefits = new HBox(24);
        benefits.setAlignment(Pos.CENTER_LEFT);
        benefits.getChildren().addAll(
                benefitGroup("🍽", I18n.t("home.benefit1"), I18n.t("home.benefit1Text")),
                benefitGroup("🚚", I18n.t("home.benefit2"), I18n.t("home.benefit2Text")),
                benefitGroup("🥗", I18n.t("home.benefit3"), I18n.t("home.benefit3Text"))
        );

        content.getChildren().addAll(hero, benefits);

        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background-color: transparent; -fx-background: transparent;");
        root.setCenter(scroll);

        HBox topBar = new HBox();
        topBar.getStyleClass().add("top-bar");
        topBar.setPadding(new Insets(16, 24, 16, 24));
        topBar.setAlignment(Pos.CENTER_RIGHT);
        Button langBtn = new Button(I18n.t("lang.switch"));
        langBtn.getStyleClass().add("ghost-button");
        langBtn.setOnAction(e -> {
            I18n.setLanguage(I18n.current() == I18n.Language.EN ? I18n.Language.AR : I18n.Language.EN);
            FoodDeliveryApp.showHome();
        });
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        topBar.getChildren().addAll(spacer, langBtn);
        root.setTop(topBar);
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
                navItem("🏠", I18n.t("home.signIn"), true),
                navItem("🍽", I18n.t("nav.restaurants"), false),
                navItem("📦", I18n.t("nav.orderStatus"), false)
        );
        return sidebar;
    }

    private Button navItem(String icon, String text, boolean active) {
        Button btn = new Button(text);
        btn.setGraphic(new Label(icon));
        btn.getStyleClass().add("nav-button");
        if (active) btn.getStyleClass().add("nav-button-active");
        btn.setMaxWidth(Double.MAX_VALUE);
        btn.setDisable(!active);
        return btn;
    }

    private HBox benefitGroup(String icon, String title, String text) {
        HBox group = new HBox(12);
        group.getStyleClass().add("benefit-item");
        group.setAlignment(Pos.CENTER_LEFT);
        Label ic = new Label(icon);
        ic.setStyle("-fx-font-size: 28px;");
        VBox textBox = new VBox(2);
        Label t = new Label(title);
        t.getStyleClass().add("subheading");
        t.setStyle("-fx-font-size: 15px;");
        Label d = new Label(text);
        d.getStyleClass().add("muted");
        d.setWrapText(true);
        d.setMaxWidth(220);
        textBox.getChildren().addAll(t, d);
        group.getChildren().addAll(ic, textBox);
        return group;
    }

    private StackPane createImageContainer(String resourcePath, double w, double h) {
        StackPane pane = new StackPane();
        pane.setPrefSize(w, h);
        pane.setMinSize(200, 160);
        pane.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        Label fallback = new Label(I18n.t("image.unavailable"));
        fallback.getStyleClass().add("image-fallback");
        pane.getChildren().add(fallback);
        try {
            Image img = new Image(getClass().getResourceAsStream(resourcePath));
            if (!img.isError()) {
                ImageView iv = new ImageView(img);
                iv.setPreserveRatio(true);
                iv.setFitWidth(w);
                iv.setFitHeight(h);
                pane.getChildren().setAll(iv);
            }
        } catch (Exception ignored) { }
        return pane;
    }

    public BorderPane getRoot() { return root; }
}


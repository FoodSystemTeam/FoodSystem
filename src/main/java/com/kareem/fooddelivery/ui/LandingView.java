package com.kareem.fooddelivery.ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.layout.*;
import javafx.scene.text.Text;

/**
 * Public landing page for Smart Food Delivery.
 * <p>
 * This is the unauthenticated entry screen displayed when the application
 * starts. It provides Sign In and Get Started entry points (both lead to the
 * login flow, since customer registration is not supported by the backend
 * contract) and a language switcher. No session is required.
 */
public class LandingView {

    private final BorderPane root = new BorderPane();

    public LandingView() {
        root.getStyleClass().add("landing-root");

// Navigation Header
        HBox navHeader = new HBox();
        navHeader.getStyleClass().add("landing-nav-header");
        navHeader.setPadding(new Insets(16, 24, 16, 24));
        navHeader.setAlignment(Pos.CENTER_LEFT);

        Text appName = new Text(I18n.t("app.title"));
        appName.getStyleClass().add("landing-nav-title");

        root.setTop(navHeader);

        // Hero Center: Two-column layout with food photograph
        Image heroImage = new Image(
                getClass().getResource("/images/hero.jpg").toExternalForm(), true);
        BackgroundImage bgImage = new BackgroundImage(
                heroImage,
                BackgroundRepeat.NO_REPEAT,
                BackgroundRepeat.NO_REPEAT,
                BackgroundPosition.CENTER,
                BackgroundSize.DEFAULT);

        Pane heroBackground = new Pane();
        heroBackground.getStyleClass().add("landing-hero-background");
        heroBackground.setBackground(new Background(bgImage));

        VBox heroContent = new VBox(24);
        heroContent.getStyleClass().add("landing-hero-content");
        heroContent.setAlignment(Pos.CENTER);
        heroContent.setPadding(new Insets(40, 40, 60, 40));
        heroContent.setMaxWidth(800);
        VBox.setVgrow(heroContent, Priority.ALWAYS);

        Text logo = new Text(I18n.t("landing.logo"));
        logo.getStyleClass().add("landing-logo");

        Text headline = new Text(I18n.t("landing.headline"));
        headline.getStyleClass().add("landing-headline");
        headline.setWrappingWidth(600);
        headline.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);

        Text tagline = new Text(I18n.t("landing.tagline"));
        tagline.getStyleClass().add("landing-tagline");
        tagline.setWrappingWidth(600);
        tagline.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);

        Text description = new Text(I18n.t("landing.description"));
        description.getStyleClass().add("landing-description");
        description.setWrappingWidth(550);
        description.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);

        Button signInBtn = new Button(I18n.t("landing.signin"));
        signInBtn.getStyleClass().add("primary-button");
        signInBtn.setMaxWidth(280);
        signInBtn.setOnAction(e -> FoodDeliveryApp.showLogin());

        Button getStartedBtn = new Button(I18n.t("landing.getstarted"));
        getStartedBtn.getStyleClass().add("secondary-button");
        getStartedBtn.setMaxWidth(280);
        getStartedBtn.setOnAction(e -> FoodDeliveryApp.showLogin("customer"));

        HBox buttonBox = new HBox(24, signInBtn, getStartedBtn);
        buttonBox.setAlignment(Pos.CENTER);
        buttonBox.setPadding(new Insets(12, 0, 0, 0));

        heroContent.getChildren().addAll(logo, headline, tagline, description, buttonBox);

        StackPane hero = new StackPane();
        hero.getChildren().addAll(heroBackground, heroContent);
        StackPane.setAlignment(heroContent, Pos.CENTER);
        hero.setMaxWidth(Float.MAX_VALUE);

        root.setCenter(hero);

        // Restaurant Categories Section
        Label restaurantsHeading = new Label(I18n.t("restaurants.heading"));
        restaurantsHeading.getStyleClass().add("restaurant-heading");

        VBox restaurantGrid = new VBox(16);
        restaurantGrid.getStyleClass().add("landing-restaurant-grid");
        restaurantGrid.setPadding(new Insets(24, 40, 24, 40));
        restaurantGrid.setMaxWidth(1200);
        VBox.setVgrow(restaurantGrid, Priority.ALWAYS);

        Label noRestaurants = new Label(I18n.t("empty.restaurants"));
        noRestaurants.getStyleClass().add("empty-state");
        noRestaurants.setAlignment(Pos.CENTER);
        noRestaurants.setPadding(new Insets(80, 0, 80, 0));
        restaurantGrid.getChildren().add(noRestaurants);

        root.setBottom(restaurantGrid);

    }

    public BorderPane getRoot() {
        return root;
    }
}

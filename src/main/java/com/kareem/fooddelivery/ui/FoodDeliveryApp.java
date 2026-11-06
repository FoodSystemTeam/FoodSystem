package com.kareem.fooddelivery.ui;

import com.kareem.fooddelivery.model.Role;
import com.kareem.fooddelivery.model.User;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class FoodDeliveryApp extends Application {
    private static Stage primaryStage;

    @Override
    public void start(Stage stage) {
        primaryStage = stage;
        stage.setMinWidth(760);
        stage.setMinHeight(560);
        stage.setWidth(1180);
        stage.setHeight(760);
        showLogin();
        stage.show();
    }

    public static void showHome() {
        HomeView view = new HomeView();
        Scene scene = new Scene(view.getRoot());
        scene.getStylesheets().add(FoodDeliveryApp.class.getResource("/ui/styles.css").toExternalForm());
        applyDirection(scene);
        primaryStage.setScene(scene);
        primaryStage.setTitle(I18n.t("app.title"));
    }

    public static void showLogin() {
        LoginView view = new LoginView();
        Scene scene = new Scene(view.getRoot());
        scene.getStylesheets().add(FoodDeliveryApp.class.getResource("/ui/styles.css").toExternalForm());
        applyDirection(scene);
        primaryStage.setScene(scene);
        primaryStage.setTitle(I18n.t("app.title"));
    }

    public static void showMain() {
        User user = AppContext.INSTANCE.currentUser;
        if (user != null && user.getRole() == Role.MANAGER) {
            showManager();
        } else {
            showCustomer();
        }
    }

    public static void showCustomer() {
        MainView view = new MainView();
        Scene scene = new Scene(view.getRoot());
        scene.getStylesheets().add(FoodDeliveryApp.class.getResource("/ui/styles.css").toExternalForm());
        applyDirection(scene);
        primaryStage.setScene(scene);
        primaryStage.setTitle(I18n.t("app.title"));
    }

    public static void showManager() {
        ManagerView view = new ManagerView();
        Scene scene = new Scene(view.getRoot());
        scene.getStylesheets().add(FoodDeliveryApp.class.getResource("/ui/styles.css").toExternalForm());
        applyDirection(scene);
        primaryStage.setScene(scene);
        primaryStage.setTitle(I18n.t("app.title"));
    }

    public static void showCustomerDashboard() { showCustomer(); }
    public static void showManagerDashboard() { showManager(); }

    public static void applyDirection(Scene scene) {
        scene.getRoot().setNodeOrientation(I18n.isRtl()
                ? javafx.geometry.NodeOrientation.RIGHT_TO_LEFT
                : javafx.geometry.NodeOrientation.LEFT_TO_RIGHT);
    }

    public static void main(String[] args) {
        launch(args);
    }
}

package com.kareem.fooddelivery.ui;

import javafx.scene.layout.VBox;
import javafx.scene.shape.SVGPath;
import javafx.geometry.Insets;
import javafx.scene.control.Label;

/** Builds the reusable brand block displayed in dashboard sidebars. */
public final class SidebarBrand {
    private SidebarBrand() { }

    /**
     * Creates the sidebar brand node.
     *
     * @return a styled vertical layout containing the brand mark and text
     */
    public static VBox create() {
        SVGPath cloche = new SVGPath();
        cloche.setContent("M 6 46 C 6 26, 20 12, 40 12 C 60 12, 74 26, 74 46 L 82 50 L 82 56 L -2 56 L -2 50 Z M 40 6 C 36 6, 36 12, 40 12 C 44 12, 44 6, 40 6 Z");
        cloche.getStyleClass().add("sidebar-logo-icon");

        Label line1 = new Label(I18n.t("brand.line1"));
        line1.getStyleClass().add("sidebar-title");
        Label line2 = new Label(I18n.t("brand.line2"));
        line2.getStyleClass().add("sidebar-title-accent");

        Label tag = new Label(I18n.t("brand.sidebarTag"));
        tag.getStyleClass().add("sidebar-tag");
        tag.setWrapText(true);

        VBox box = new VBox(4, cloche, line1, line2, tag);
        box.getStyleClass().add("sidebar-brand");
        box.setPadding(new Insets(4, 0, 12, 0));
        return box;
    }
}

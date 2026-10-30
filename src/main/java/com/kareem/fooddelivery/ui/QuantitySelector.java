package com.kareem.fooddelivery.ui;

import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;

public class QuantitySelector extends HBox {
    private final IntegerProperty value = new SimpleIntegerProperty(1);
    private final int min;
    private final int max;
    private final Button minusBtn;
    private final Label valueLabel;
    private final Button plusBtn;

    public QuantitySelector(int min, int max, int initial) {
        this.min = min;
        this.max = max;
        getStyleClass().add("quantity-selector");
        setAlignment(Pos.CENTER);
        setSpacing(6);

        minusBtn = new Button("−");
        minusBtn.getStyleClass().addAll("quantity-button", "quantity-minus");
        minusBtn.setFocusTraversable(true);
        minusBtn.setAccessibleText("Decrease quantity");
        minusBtn.setOnAction(e -> decrement());

        valueLabel = new Label();
        valueLabel.getStyleClass().add("quantity-value");
        valueLabel.setAlignment(Pos.CENTER);
        valueLabel.setMinWidth(28);

        plusBtn = new Button("+");
        plusBtn.getStyleClass().addAll("quantity-button", "quantity-plus");
        plusBtn.setFocusTraversable(true);
        plusBtn.setAccessibleText("Increase quantity");
        plusBtn.setOnAction(e -> increment());

        getChildren().addAll(minusBtn, valueLabel, plusBtn);

        setFocusTraversable(true);
        addEventHandler(KeyEvent.KEY_PRESSED, e -> {
            if (e.getCode() == KeyCode.UP || e.getCode() == KeyCode.RIGHT
                    || e.getCode() == KeyCode.PLUS || e.getCode() == KeyCode.ADD) {
                increment();
                e.consume();
            } else if (e.getCode() == KeyCode.DOWN || e.getCode() == KeyCode.LEFT
                    || e.getCode() == KeyCode.MINUS || e.getCode() == KeyCode.SUBTRACT) {
                decrement();
                e.consume();
            }
        });

        setValue(Math.max(min, Math.min(max, initial)));
        value.addListener((obs, old, nv) -> {
            valueLabel.setText(String.valueOf(nv.intValue()));
            updateDisabled();
        });
        valueLabel.setText(String.valueOf(getValue()));
        updateDisabled();
    }

    public int getValue() { return value.get(); }
    public void setValue(int v) {
        int clamped = Math.max(min, Math.min(max, v));
        value.set(clamped);
    }
    public IntegerProperty valueProperty() { return value; }

    public void increment() {
        if (getValue() < max) setValue(getValue() + 1);
    }
    public void decrement() {
        if (getValue() > min) setValue(getValue() - 1);
    }

    private void updateDisabled() {
        minusBtn.setDisable(getValue() <= min);
        plusBtn.setDisable(getValue() >= max);
    }
}

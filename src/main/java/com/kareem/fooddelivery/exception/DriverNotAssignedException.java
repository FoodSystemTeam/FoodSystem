package com.kareem.fooddelivery.exception;

public class DriverNotAssignedException extends IllegalOrderStateException {
    public DriverNotAssignedException() {
        super("Assign a driver before dispatching the order");
    }
}

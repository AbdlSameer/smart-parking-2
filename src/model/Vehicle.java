package model;

import java.time.Duration;

public abstract class Vehicle implements Payable {
    private String plateNumber;
    private int ownerID;
    private String model;
    private String brand;
    private Color color;

    public Vehicle(String plateNumber, int ownerID, String model, String brand, Color color) {
        this.plateNumber = plateNumber;
        this.ownerID = ownerID;
        this.model = model;
        this.brand = brand;
        this.color = color;
    }

    // ── Abstract fee method, implemented by each vehicle type ─────────────────
    @Override
    public abstract double calculateFee(Duration duration);

    // ── Getters & Setters ─────────────────────────────────────────────────────

    public String getPlateNumber() {
        return plateNumber;
    }

    public void setPlateNumber(String plateNumber) {
        this.plateNumber = plateNumber;
    }

    public int getOwnerID() {
        return ownerID;
    }

    public void setOwnerID(int ownerID) {
        this.ownerID = ownerID;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public String getBrand() {
        return brand;
    }

    public void setBrand(String brand) {
        this.brand = brand;
    }

    public Color getColor() {
        return color;
    }

    public void setColor(Color color) {
        this.color = color;
    }

    @Override
    public String toString() {
        return brand + " " + model + " [" + plateNumber + "] - " + color;
    }
}

package model;

import java.time.Duration;

public class Scooter extends Vehicle {

    public Scooter(String plateNumber, int ownerID, String model, String brand, Color color) {
        super(plateNumber, ownerID, model, brand, color);
    }

    @Override
    public double calculateFee(Duration duration) {
        long minutes = duration.toMinutes();
        return Math.ceil(minutes / 30.0) * 2.0; // $2 per 30 minutes
    }
}

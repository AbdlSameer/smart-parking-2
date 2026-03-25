package model;

import java.time.Duration;

public class Van extends Vehicle {

    public Van(String plateNumber, int ownerID, String model, String brand, Color color) {
        super(plateNumber, ownerID, model, brand, color);
    }

    @Override
    public double calculateFee(Duration duration) {
        long minutes = duration.toMinutes();
        return Math.ceil(minutes / 60.0) * 7.0; // $7 per hour or part thereof
    }
}

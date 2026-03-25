package model;

import java.time.Duration;

public class Bicycle extends Vehicle {

    public Bicycle(String plateNumber, int ownerID, String model, String brand, Color color) {
        super(plateNumber, ownerID, model, brand, color);
    }

    @Override
    public double calculateFee(Duration duration) {
        return 0.0; // Free parking for bicycles
    }
}

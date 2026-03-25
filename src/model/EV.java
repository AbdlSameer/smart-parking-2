package model;

import java.time.Duration;

public class EV extends Vehicle {

    public EV(String plateNumber, int ownerID, String model, String brand, Color color) {
        super(plateNumber, ownerID, model, brand, color);
    }

    @Override
    public double calculateFee(Duration duration) {
        long minutes = duration.toMinutes();
        return (Math.ceil(minutes / 60.0) * 6.0) + 2.0; // $6/hr + $2 charging fee
    }
}

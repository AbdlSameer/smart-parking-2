package model;

import java.time.Duration;

public interface Payable {
    // Renamed from calculatePay → calculateFee to match all subclass overrides
    public double calculateFee(Duration duration);
}

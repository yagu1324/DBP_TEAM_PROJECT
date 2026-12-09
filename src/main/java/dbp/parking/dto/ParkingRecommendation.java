package dbp.parking.dto;

import java.math.BigDecimal;

public record ParkingRecommendation(String parkingId, String parkingName, String address,
        int capacity, int occupied, int availableSpaces, BigDecimal congestionPercent,
        int availableChargers, long baseFee) {}

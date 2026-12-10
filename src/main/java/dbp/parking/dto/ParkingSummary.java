package dbp.parking.dto;

import java.math.BigDecimal;

public record ParkingSummary(
        String parkingId,
        String parkingName,
        int capacity,
        int occupied,
        int availableSpaces,
        BigDecimal congestionPercent,
        boolean chargingAvailable) {
    public ParkingSummary(String id, String name, int capacity, int occupied, boolean chargingAvailable) {
        this(id, name, capacity, occupied, capacity - occupied,
                BigDecimal.valueOf(occupied * 100L).divide(BigDecimal.valueOf(capacity),
                        2, java.math.RoundingMode.HALF_UP), chargingAvailable);
    }
}

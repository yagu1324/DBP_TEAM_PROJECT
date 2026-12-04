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
}

package dbp.parking.dto;

import java.math.BigDecimal;

public record ParkingUsageStats(String parkingId, String parkingName, long entries,
        long completedExits, BigDecimal averageStayMinutes) {}

package dbp.parking.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ParkingAlert(LocalDateTime occurredAt, String parkingName,
                           BigDecimal congestionPercent, String message) {}

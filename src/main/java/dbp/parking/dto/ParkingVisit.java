package dbp.parking.dto;

import java.time.LocalDateTime;

public record ParkingVisit(long visitId, String vehicleNumber, String parkingId, String parkingName,
        LocalDateTime enteredAt, LocalDateTime exitedAt, Integer stayMinutes, Long fee,
        int occupied, int availableSpaces) {}

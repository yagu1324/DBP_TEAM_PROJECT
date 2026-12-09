package dbp.parking.dto;

public record ParkingCountMismatch(String parkingId, String parkingName,
        long storedCount, long activeRecords, long difference) {}

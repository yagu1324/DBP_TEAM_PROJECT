package dbp.parking.repository;

import dbp.parking.dto.ParkingSummary;
import java.util.List;

public interface ParkingQueryRepository {
    List<ParkingSummary> findByRegion(String regionCode);
}

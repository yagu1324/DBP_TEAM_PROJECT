package dbp.parking.repository;

import dbp.parking.dto.*;
import java.time.LocalDate;
import java.util.List;

public interface ParkingProcedureRepository {
    List<ParkingRecommendation> recommend(String regionCode, boolean needsCharging);
    List<ParkingUsageStats> usageStats(LocalDate start, LocalDate end);
    List<ParkingCountMismatch> checkCounts();
}

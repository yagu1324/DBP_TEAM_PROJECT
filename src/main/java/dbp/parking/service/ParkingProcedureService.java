package dbp.parking.service;

import dbp.parking.dto.*;
import dbp.parking.repository.ParkingProcedureRepository;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class ParkingProcedureService {
    private final ParkingProcedureRepository repository;

    public ParkingProcedureService(ParkingProcedureRepository repository) {
        this.repository = repository;
    }

    public List<ParkingRecommendation> recommend(String regionCode, boolean needsCharging) {
        if (regionCode == null || regionCode.isBlank()) {
            throw new IllegalArgumentException("지역을 선택해 주세요.");
        }
        return repository.recommend(regionCode.strip(), needsCharging);
    }

    public List<ParkingUsageStats> usageStats(LocalDate start, LocalDate end) {
        if (start == null || end == null || start.isAfter(end)) {
            throw new IllegalArgumentException("통계 조회 기간을 확인해 주세요.");
        }
        return repository.usageStats(start, end);
    }

    public List<ParkingCountMismatch> checkCounts() {
        return repository.checkCounts();
    }
}

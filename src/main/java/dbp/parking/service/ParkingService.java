package dbp.parking.service;

import dbp.parking.dto.ParkingSummary;
import dbp.parking.repository.ParkingQueryRepository;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class ParkingService {
    private final ParkingQueryRepository repository;

    public ParkingService(ParkingQueryRepository repository) {
        this.repository = repository;
    }

    public List<ParkingSummary> findByRegion(String regionCode) {
        if (regionCode == null || regionCode.isBlank()) {
            throw new IllegalArgumentException("지역을 선택해 주세요.");
        }
        return repository.findByRegion(regionCode.strip());
    }
}

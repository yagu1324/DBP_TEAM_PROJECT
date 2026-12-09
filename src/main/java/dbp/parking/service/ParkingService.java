package dbp.parking.service;

import dbp.parking.dto.ParkingSummary;
import dbp.parking.dto.ParkingRegion;
import dbp.parking.repository.ParkingRegionRepository;
import dbp.parking.repository.ParkingQueryRepository;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class ParkingService {
    private final ParkingQueryRepository repository;

    private final ParkingRegionRepository regions;

    public ParkingService(ParkingQueryRepository repository, ParkingRegionRepository regions) {
        this.repository = repository;
        this.regions = regions;
    }

    public List<ParkingRegion> findRegions() {
        return regions.findAll();
    }

    public List<ParkingSummary> findByRegion(String regionCode) {
        if (regionCode == null || regionCode.isBlank()) {
            throw new IllegalArgumentException("지역을 선택해 주세요.");
        }
        return repository.findByRegion(regionCode.strip());
    }
}

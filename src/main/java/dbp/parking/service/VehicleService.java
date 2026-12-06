package dbp.parking.service;

import dbp.parking.dto.ParkingVisit;
import dbp.parking.repository.VehicleVisitRepository;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class VehicleService {
    private static final ZoneId PARKING_ZONE = ZoneId.of("Asia/Seoul");
    private static final Set<String> TYPES = Set.of("G", "E", "H");
    private final VehicleVisitRepository repository;

    public VehicleService(VehicleVisitRepository repository) {
        this.repository = repository;
    }

    public List<ParkingVisit> activeVisits() {
        return repository.activeVisits();
    }

    @Transactional
    public ParkingVisit enter(String vehicleNumber, String vehicleType, String parkingId, boolean chargingZone) {
        if (vehicleNumber == null || vehicleNumber.isBlank() || parkingId == null || parkingId.isBlank()) {
            throw new IllegalArgumentException("차량번호와 주차장을 입력해 주세요.");
        }
        if (vehicleType == null || !TYPES.contains(vehicleType)) {
            throw new IllegalArgumentException("차량 종류는 G, E, H 중에서 선택해 주세요.");
        }
        String plate = vehicleNumber.strip();
        repository.registerVehicle(plate, vehicleType);
        try {
            return repository.enter(plate, parkingId.strip(), chargingZone, LocalDateTime.now(PARKING_ZONE));
        } catch (DuplicateKeyException ex) {
            throw new IllegalStateException("이미 입차한 차량입니다.", ex);
        } catch (DataAccessException ex) {
            if (ex.getMostSpecificCause() instanceof SQLException sql && sql.getErrorCode() == 20001) {
                throw new IllegalStateException("만차입니다. 입차할 수 없습니다.", ex);
            }
            throw ex;
        }
    }

    @Transactional
    public ParkingVisit exit(long visitId) {
        return repository.exit(visitId, LocalDateTime.now(PARKING_ZONE));
    }
}

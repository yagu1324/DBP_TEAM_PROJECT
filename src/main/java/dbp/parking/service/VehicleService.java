package dbp.parking.service;

import dbp.parking.dto.ParkingVisit;
import dbp.parking.dto.ParkingOption;
import dbp.parking.repository.VehicleVisitRepository;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;
import java.sql.Connection;
import javax.sql.DataSource;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.stereotype.Service;

@Service
public class VehicleService {
    private static final ZoneId PARKING_ZONE = ZoneId.of("Asia/Seoul");
    private static final Set<String> TYPES = Set.of("G", "E", "H");
    private final VehicleVisitRepository repository;

    private final DataSource dataSource;

    public VehicleService(VehicleVisitRepository repository, DataSource dataSource) {
        this.dataSource = dataSource;
        this.repository = repository;
    }

    public List<ParkingOption> findParkings() {
        try (Connection connection = dataSource.getConnection()) {
            return repository.findParkings(connection);
        } catch (SQLException ex) {
            throw new DataAccessResourceFailureException("주차장 목록 조회 실패", ex);
        }
    }

    public List<ParkingVisit> activeVisits() {
        try (Connection connection = dataSource.getConnection()) {
            return repository.activeVisits(connection);
        } catch (SQLException ex) {
            throw new DataAccessResourceFailureException("주차 중인 차량 조회 실패", ex);
        }
    }

    public ParkingVisit enter(String vehicleNumber, String vehicleType, String parkingId, boolean chargingZone) {
        if (vehicleNumber == null || vehicleNumber.isBlank() || parkingId == null || parkingId.isBlank()) {
            throw new IllegalArgumentException("차량번호와 주차장을 입력해 주세요.");
        }
        if (vehicleType == null || !TYPES.contains(vehicleType)) {
            throw new IllegalArgumentException("차량 종류는 G, E, H 중에서 선택해 주세요.");
        }
        String plate = vehicleNumber.strip();
        try (Connection connection = dataSource.getConnection()) {
            connection.setAutoCommit(false);
            try {
                repository.registerVehicle(connection, plate, vehicleType);
                ParkingVisit visit = repository.enter(connection, plate, parkingId.strip(), chargingZone,
                        LocalDateTime.now(PARKING_ZONE));
                connection.commit();
                return visit;
            } catch (SQLException | RuntimeException ex) {
                connection.rollback();
                throw ex;
            }
        } catch (SQLException ex) {
            throw new DataAccessResourceFailureException("입차 처리 실패", ex);
        }
    }

    public ParkingVisit exit(long visitId) {
        try (Connection connection = dataSource.getConnection()) {
            connection.setAutoCommit(false);
            try {
                ParkingVisit visit = repository.exit(connection, visitId, LocalDateTime.now(PARKING_ZONE));
                connection.commit();
                return visit;
            } catch (SQLException | RuntimeException ex) {
                connection.rollback();
                throw ex;
            }
        } catch (SQLException ex) {
            throw new DataAccessResourceFailureException("출차 처리 실패", ex);
        }
    }
}

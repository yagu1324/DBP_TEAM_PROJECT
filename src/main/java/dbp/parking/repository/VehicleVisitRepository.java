package dbp.parking.repository;

import dbp.parking.dto.ParkingVisit;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

@Repository
public class VehicleVisitRepository {
    private final JdbcTemplate jdbc;

    public VehicleVisitRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private static final String VISITS = """
            SELECT u.이용기록_ID, u.차량_번호, u.주차장_식별자, p.주차장명,
                   u.입차_시간, u.출차_시간, u.체류시간_분, u.주차요금,
                   p.현재_주차_중인_차량_수 AS occupied,
                   p.총_주차_가능_면수 - p.현재_주차_중인_차량_수 AS available
            FROM 이용기록 u JOIN 주차장 p ON p.주차장_식별자 = u.주차장_식별자
            """;

    private static final RowMapper<ParkingVisit> VISIT = (r, n) -> {
        Timestamp exit = r.getTimestamp("출차_시간");
        return new ParkingVisit(r.getLong("이용기록_ID"), r.getString("차량_번호"),
                r.getString("주차장_식별자"), r.getString("주차장명"),
                r.getTimestamp("입차_시간").toLocalDateTime(), exit == null ? null : exit.toLocalDateTime(),
                r.getObject("체류시간_분", Integer.class), r.getObject("주차요금", Long.class),
                r.getInt("occupied"), r.getInt("available"));
    };

    public List<ParkingVisit> activeVisits() {
        return jdbc.query(VISITS + " WHERE u.출차_시간 IS NULL ORDER BY u.입차_시간, u.이용기록_ID", VISIT);
    }

    public void registerVehicle(String plate, String type) {
        try {
            jdbc.update("INSERT INTO 차량 (차량_번호, 차량_종류) VALUES (?, ?)", plate, type);
        } catch (DuplicateKeyException existingVehicle) {
            String saved = jdbc.queryForObject("SELECT 차량_종류 FROM 차량 WHERE 차량_번호 = ?", String.class, plate);
            if (!type.equals(saved)) {
                throw new IllegalArgumentException("등록된 차량 종류와 입력값이 다릅니다.");
            }
        }
    }

    public ParkingVisit enter(String plate, String parkingId, boolean charging, LocalDateTime time) {
        String period = time.getHour() < 12 ? "오전" : time.getHour() < 18 ? "오후" : "저녁";
        String day = time.getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.KOREAN);
        jdbc.update("""
                INSERT INTO 이용기록 (차량_번호, 주차장_식별자, 입차_시간, 요일, 시간대_구분, 충전구역_점유_여부)
                VALUES (?, ?, ?, ?, ?, ?)
                """, plate, parkingId, Timestamp.valueOf(time), day, period, charging ? "Y" : "N");
        return jdbc.queryForObject(VISITS + " WHERE u.차량_번호 = ? AND u.출차_시간 IS NULL", VISIT, plate);
    }

    public ParkingVisit exit(long visitId, LocalDateTime time) {
        int updated = jdbc.update("""
                UPDATE 이용기록 SET 출차_시간 = ?
                WHERE 이용기록_ID = ? AND 출차_시간 IS NULL
                """, Timestamp.valueOf(time), visitId);
        if (updated == 0) {
            throw new IllegalStateException("현재 주차 중인 이용기록이 없습니다.");
        }
        return jdbc.queryForObject(VISITS + " WHERE u.이용기록_ID = ?", VISIT, visitId);
    }
}

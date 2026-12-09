package dbp.parking.repository;

import dbp.parking.dto.ParkingVisit;
import dbp.parking.dto.ParkingOption;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Component;

@Component
public class VehicleVisitRepository {
    private static final String VISITS = """
            SELECT u.이용기록_ID, u.차량_번호, u.주차장_식별자, p.주차장명,
                   u.입차_시간, u.출차_시간, u.체류시간_분, u.주차요금,
                   p.현재_주차_중인_차량_수 AS occupied,
                   p.총_주차_가능_면수 - p.현재_주차_중인_차량_수 AS available
            FROM 이용기록 u JOIN 주차장 p ON p.주차장_식별자 = u.주차장_식별자
            """;

    private static ParkingVisit readVisit(ResultSet r) throws SQLException {
        Timestamp exit = r.getTimestamp("출차_시간");
        return new ParkingVisit(r.getLong("이용기록_ID"), r.getString("차량_번호"),
                r.getString("주차장_식별자"), r.getString("주차장명"),
                r.getTimestamp("입차_시간").toLocalDateTime(), exit == null ? null : exit.toLocalDateTime(),
                r.getObject("체류시간_분", Integer.class), r.getObject("주차요금", Long.class),
                r.getInt("occupied"), r.getInt("available"));
    }

    public List<ParkingOption> findParkings(Connection connection) throws SQLException {
        List<ParkingOption> parkings = new ArrayList<>();
        String sql = "SELECT 주차장_식별자, 주차장명 FROM 주차장 ORDER BY 주차장_식별자";
        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                parkings.add(new ParkingOption(rows.getString(1), rows.getString(2)));
            }
        }
        return parkings;
    }

    public List<ParkingVisit> activeVisits(Connection connection) throws SQLException {
        String sql = VISITS + " WHERE u.출차_시간 IS NULL ORDER BY u.입차_시간, u.이용기록_ID";
        List<ParkingVisit> visits = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                visits.add(readVisit(rows));
            }
        }
        return visits;
    }

    public void registerVehicle(Connection connection, String plate, String type) throws SQLException {
        try (PreparedStatement insert = connection.prepareStatement("INSERT INTO 차량 (차량_번호, 차량_종류) VALUES (?, ?)")) {
            insert.setString(1, plate);
            insert.setString(2, type);
            insert.executeUpdate();
            return;
        } catch (SQLException ex) {
            if (!isDuplicate(ex)) {
                throw ex;
            }
        }
        try (PreparedStatement lookup = connection.prepareStatement("SELECT 차량_종류 FROM 차량 WHERE 차량_번호 = ?")) {
            lookup.setString(1, plate);
            try (ResultSet rows = lookup.executeQuery()) {
                if (!rows.next() || !type.equals(rows.getString(1))) {
                    throw new IllegalArgumentException("등록된 차량 종류와 입력값이 다릅니다.");
                }
            }
        }
    }

    private static boolean isDuplicate(SQLException ex) {
        return ex.getErrorCode() == 1 || "23505".equals(ex.getSQLState());
    }

    public ParkingVisit enter(Connection connection, String plate, String parkingId, boolean charging,
                              LocalDateTime time) throws SQLException {
        String sql = """
                INSERT INTO 이용기록 (차량_번호, 주차장_식별자, 입차_시간, 요일, 시간대_구분, 충전구역_점유_여부)
                VALUES (?, ?, ?, ?, ?, ?)
                """;
        try (PreparedStatement insert = connection.prepareStatement(sql)) {
            insert.setString(1, plate);
            insert.setString(2, parkingId);
            insert.setTimestamp(3, Timestamp.valueOf(time));
            insert.setString(4, time.getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.KOREAN));
            insert.setString(5, time.getHour() < 12 ? "오전" : time.getHour() < 18 ? "오후" : "저녁");
            insert.setString(6, charging ? "Y" : "N");
            insert.executeUpdate();
        } catch (SQLException ex) {
            if (isDuplicate(ex)) {
                throw new IllegalStateException("이미 입차한 차량입니다.", ex);
            }
            if (ex.getErrorCode() == 20001) {
                throw new IllegalStateException("만차입니다. 입차할 수 없습니다.", ex);
            }
            throw ex;
        }
        try (PreparedStatement lookup = connection.prepareStatement(VISITS + " WHERE u.차량_번호 = ? AND u.출차_시간 IS NULL")) {
            lookup.setString(1, plate);
            return readOne(lookup);
        }
    }

    public ParkingVisit exit(Connection connection, long visitId, LocalDateTime time) throws SQLException {
        String sql = "UPDATE 이용기록 SET 출차_시간 = ? WHERE 이용기록_ID = ? AND 출차_시간 IS NULL";
        try (PreparedStatement update = connection.prepareStatement(sql)) {
            update.setTimestamp(1, Timestamp.valueOf(time));
            update.setLong(2, visitId);
            if (update.executeUpdate() == 0) {
                throw new IllegalStateException("현재 주차 중인 이용기록이 없습니다.");
            }
        }
        try (PreparedStatement lookup = connection.prepareStatement(VISITS + " WHERE u.이용기록_ID = ?")) {
            lookup.setLong(1, visitId);
            return readOne(lookup);
        }
    }

    private ParkingVisit readOne(PreparedStatement lookup) throws SQLException {
        try (ResultSet rows = lookup.executeQuery()) {
            if (!rows.next()) {
                throw new SQLException("처리한 이용기록을 찾지 못했습니다.");
            }
            return readVisit(rows);
        }
    }
}

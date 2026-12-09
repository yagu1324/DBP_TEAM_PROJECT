package dbp.parking.repository;

import dbp.parking.dto.ParkingSummary;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import javax.sql.DataSource;
import org.springframework.dao.DataAccessResourceFailureException;

public class JdbcParkingQueryRepository implements ParkingQueryRepository {
    static final String FIND_BY_REGION = """
            SELECT p.주차장_식별자 AS parking_id, p.주차장명 AS parking_name,
                   p.총_주차_가능_면수 AS capacity, p.현재_주차_중인_차량_수 AS occupied,
                   p.총_주차_가능_면수 - p.현재_주차_중인_차량_수 AS available_spaces,
                   ROUND(p.현재_주차_중인_차량_수 * 100.0 / p.총_주차_가능_면수, 2) AS congestion_pct,
                   CASE WHEN EXISTS (
                       SELECT 1 FROM 전기차충전소 s
                       JOIN 전기차충전기 c ON c.충전소_식별자 = s.충전소_식별자
                       WHERE s.주차장_식별자 = p.주차장_식별자 AND c.상태 = '사용가능'
                   ) THEN 1 ELSE 0 END AS charging_available
            FROM 주차장 p
            WHERE p.지역_코드 = ?
            ORDER BY p.주차장_식별자
            """;

    private final DataSource dataSource;

    public JdbcParkingQueryRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public List<ParkingSummary> findByRegion(String regionCode) {
        List<ParkingSummary> results = new ArrayList<>();
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(FIND_BY_REGION)) {
            statement.setString(1, regionCode);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    results.add(readSummary(rows));
                }
            }
        } catch (SQLException ex) {
            throw new DataAccessResourceFailureException("지역별 주차장 현황을 조회하지 못했습니다.", ex);
        }
        return results;
    }
    static ParkingSummary readSummary(ResultSet rows) throws SQLException {
        return new ParkingSummary(
                rows.getString("parking_id"), rows.getString("parking_name"),
                rows.getInt("capacity"), rows.getInt("occupied"),
                rows.getInt("available_spaces"), rows.getBigDecimal("congestion_pct"),
                rows.getInt("charging_available") == 1);
    }
}

package dbp.parking.repository;

import dbp.parking.dto.ParkingAlert;
import java.util.List;
import javax.sql.DataSource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class ParkingAlertRepository {
    private final JdbcTemplate jdbc;

    public ParkingAlertRepository(DataSource dataSource) {
        jdbc = new JdbcTemplate(dataSource);
    }

    public List<ParkingAlert> findLatestFirst() {
        return jdbc.query("""
                SELECT a.발생_시간, p.주차장명, a.혼잡도, a.내용
                FROM 혼잡알림 a JOIN 주차장 p ON p.주차장_식별자 = a.주차장_식별자
                ORDER BY a.발생_시간 DESC, a.알림_ID DESC
                """, (row, index) -> new ParkingAlert(row.getTimestamp("발생_시간").toLocalDateTime(),
                row.getString("주차장명"), row.getBigDecimal("혼잡도"), row.getString("내용")));
    }
}

package dbp.parking.repository;

import dbp.parking.dto.ParkingSummary;
import java.util.List;
import javax.sql.DataSource;
import org.springframework.jdbc.core.JdbcTemplate;

public class JdbcTemplateParkingQueryRepository implements ParkingQueryRepository {
    private final JdbcTemplate jdbc;

    public JdbcTemplateParkingQueryRepository(DataSource dataSource) {
        jdbc = new JdbcTemplate(dataSource);
    }

    @Override
    public List<ParkingSummary> findByRegion(String regionCode) {
        return jdbc.query(JdbcParkingQueryRepository.FIND_BY_REGION,
                (rows, index) -> JdbcParkingQueryRepository.readSummary(rows), regionCode);
    }
}

package dbp.parking.repository;

import dbp.parking.dto.ParkingRegion;
import java.util.List;
import javax.sql.DataSource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class ParkingRegionRepository {
    private final JdbcTemplate jdbc;

    public ParkingRegionRepository(DataSource dataSource) {
        jdbc = new JdbcTemplate(dataSource);
    }

    public List<ParkingRegion> findAll() {
        return jdbc.query("SELECT 지역_코드, 지역명 FROM 지역 ORDER BY 지역_코드",
                (row, index) -> new ParkingRegion(row.getString(1), row.getString(2)));
    }
}

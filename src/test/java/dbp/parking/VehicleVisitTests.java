package dbp.parking;

import dbp.parking.service.VehicleService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.jdbc.SqlConfig;
import static org.assertj.core.api.Assertions.*;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:visits;MODE=Oracle")
class VehicleVisitTests {
    @Autowired VehicleService service;
    @Autowired JdbcTemplate jdbc;

    @Test
    @Sql(scripts = "/vehicle-visit-test.sql", config = @SqlConfig(encoding = "UTF-8"))
    void rollsBackPartialEntryAndRejectsRepeatedCommands() {
        assertThatThrownBy(() -> service.enter("A", "G", "missing", false))
                .isInstanceOf(DataAccessException.class);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM 차량", Integer.class)).isZero();

        var visit = service.enter("A", "G", "P001", false);
        assertThat(service.activeVisits()).containsExactly(visit);
        assertThatThrownBy(() -> service.enter("A", "G", "P001", false))
                .isInstanceOf(IllegalStateException.class);
        assertThat(service.exit(visit.visitId()).exitedAt()).isNotNull();
        assertThat(service.activeVisits()).isEmpty();

        var next = service.enter("A", "G", "P001", false);
        assertThatThrownBy(() -> service.exit(visit.visitId())).isInstanceOf(IllegalStateException.class);
        assertThat(service.activeVisits()).containsExactly(next);
    }
}

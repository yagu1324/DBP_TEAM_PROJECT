package dbp.parking;

import dbp.parking.dto.ParkingRecommendation;
import dbp.parking.service.ParkingProcedureService;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import static org.assertj.core.api.Assertions.assertThat;

@EnabledIfEnvironmentVariable(named = "VERIFY_ORACLE_PROCEDURES", matches = "true")
@SpringBootTest(properties = {
        "spring.datasource.url=${DB_URL}", "spring.datasource.username=${DB_USER}",
        "spring.datasource.password=${DB_PASSWORD}", "spring.datasource.driver-class-name=oracle.jdbc.OracleDriver"
})
class OracleProcedureTests {
    @Autowired ParkingProcedureService service;

    @Test
    void readsAllThreeCursorsUsingTheTeamSeed() {
        assertThat(service.recommend("R01", false)).extracting(ParkingRecommendation::parkingId)
                .containsExactly("P002", "P001");
        assertThat(service.recommend("R01", true)).singleElement().satisfies(lot -> {
            assertThat(lot.parkingId()).isEqualTo("P002");
            assertThat(lot.availableChargers()).isEqualTo(2);
        });
        var stats = service.usageStats(LocalDate.of(2026, 11, 24), LocalDate.of(2026, 12, 1));
        assertThat(stats).hasSize(10);
        assertThat(stats).filteredOn(row -> row.parkingId().equals("P004"))
                .singleElement().satisfies(row -> assertThat(row.entries()).isEqualTo(17));
        assertThat(service.checkCounts()).isEmpty();
    }
}

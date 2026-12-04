package dbp.parking;

import dbp.parking.dto.ParkingSummary;
import dbp.parking.service.ParkingService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

@EnabledIfEnvironmentVariable(named = "VERIFY_ORACLE_SEED", matches = "true")
@SpringBootTest(properties = {
        "spring.datasource.url=${DB_URL}",
        "spring.datasource.username=${DB_USER}",
        "spring.datasource.password=${DB_PASSWORD}",
        "spring.datasource.driver-class-name=oracle.jdbc.OracleDriver"
})
class OracleSeedQueryTests {
    @Autowired
    ParkingService service;

    @Test
    void readsBusanjinLotsFromTheTeamSeed() {
        List<ParkingSummary> lots = service.findByRegion("R01");
        assertThat(lots).extracting(ParkingSummary::parkingId)
                .containsExactly("P001", "P002", "P003");
        assertThat(lots).extracting(ParkingSummary::occupied).containsExactly(4, 3, 4);
        assertThat(lots).extracting(ParkingSummary::capacity).containsExactly(5, 10, 4);
    }
}

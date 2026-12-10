package dbp.parking;

import dbp.parking.dto.ParkingSummary;
import dbp.parking.repository.JdbcTemplateParkingQueryRepository;
import dbp.parking.repository.JpaParkingQueryRepository;
import dbp.parking.repository.ParkingQueryRepository;
import dbp.parking.service.ParkingService;
import jakarta.persistence.EntityManager;
import javax.sql.DataSource;
import java.math.BigDecimal;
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
    @Autowired DataSource dataSource;
    @Autowired EntityManager entityManager;
    @Autowired dbp.parking.repository.ParkingRegionRepository regions;

    @Test
    void readsBusanjinLotsFromTheTeamSeed() {
        List<ParkingSummary> lots = service.findByRegion("R01");
        assertThat(lots).extracting(ParkingSummary::parkingId)
                .containsExactly("P001", "P002", "P003");
        assertThat(lots).extracting(ParkingSummary::occupied).containsExactly(4, 3, 4);
        assertThat(lots).extracting(ParkingSummary::capacity).containsExactly(5, 10, 4);
        assertThat(lots).extracting(ParkingSummary::chargingAvailable).containsExactly(false, true, false);
        for (ParkingQueryRepository repository : List.of(
                new JdbcTemplateParkingQueryRepository(dataSource), new JpaParkingQueryRepository(entityManager))) {
            ParkingService alternate = new ParkingService(repository, regions);
            for (String region : List.of("R01", "R02", "없는지역")) {
                assertThat(alternate.findByRegion(region)).usingRecursiveComparison()
                        .withComparatorForType(BigDecimal::compareTo, BigDecimal.class)
                        .isEqualTo(service.findByRegion(region));
            }
        }
    }
}

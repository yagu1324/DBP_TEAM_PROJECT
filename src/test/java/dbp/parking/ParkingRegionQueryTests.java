package dbp.parking;

import dbp.parking.dto.ParkingSummary;
import dbp.parking.service.ParkingService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.jdbc.SqlConfig;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:regionquery;MODE=Oracle")
class ParkingRegionQueryTests {
    @Autowired
    ParkingService service;

    @Test
    @Sql(scripts = "/region-query-test.sql", config = @SqlConfig(encoding = "UTF-8"))
    void listsEachLotOnceIncludingFullLotsAndFiltersByRegion() {
        List<ParkingSummary> lots = service.findByRegion("R01");
        assertThat(lots).extracting(ParkingSummary::parkingId)
                .containsExactly("P001", "P002", "P003");
        assertThat(lots).extracting(ParkingSummary::occupied).containsExactly(4, 3, 4);
        assertThat(lots).extracting(ParkingSummary::availableSpaces).containsExactly(1, 7, 0);
        assertThat(lots).extracting(ParkingSummary::chargingAvailable).containsExactly(false, true, false);
        assertThat(lots.get(2).congestionPercent()).isEqualByComparingTo("100");
        assertThat(service.findByRegion("R02").get(0).congestionPercent()).isEqualByComparingTo("33.33");
        assertThat(service.findByRegion("없는지역")).isEmpty();
    }
}

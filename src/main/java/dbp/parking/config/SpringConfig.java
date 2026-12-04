package dbp.parking.config;

import dbp.parking.repository.JdbcParkingQueryRepository;
import dbp.parking.repository.ParkingQueryRepository;
import javax.sql.DataSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SpringConfig {
    @Bean
    public ParkingQueryRepository parkingQueryRepository(DataSource dataSource) {
        return new JdbcParkingQueryRepository(dataSource);
    }
}

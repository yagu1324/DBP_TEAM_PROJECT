package dbp.parking.config;

import dbp.parking.repository.JdbcParkingQueryRepository;
import dbp.parking.repository.ParkingQueryRepository;
import dbp.parking.repository.JdbcTemplateParkingQueryRepository;
import dbp.parking.repository.JpaParkingQueryRepository;
import jakarta.persistence.EntityManager;
import org.springframework.beans.factory.annotation.Value;
import javax.sql.DataSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SpringConfig {
    @Bean
    public ParkingQueryRepository parkingQueryRepository(DataSource dataSource, EntityManager entityManager,
            @Value("${parking.query.repository:jdbc}") String implementation) {
        return switch (implementation) {
            case "jdbc" -> new JdbcParkingQueryRepository(dataSource);
            case "jdbc-template" -> new JdbcTemplateParkingQueryRepository(dataSource);
            case "jpa" -> new JpaParkingQueryRepository(entityManager);
            default -> throw new IllegalArgumentException("지원하지 않는 조회 방식: " + implementation);
        };
    }
}

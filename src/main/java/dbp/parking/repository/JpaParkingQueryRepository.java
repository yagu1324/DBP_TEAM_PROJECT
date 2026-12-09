package dbp.parking.repository;

import dbp.parking.dto.ParkingSummary;
import jakarta.persistence.EntityManager;
import java.util.List;

public class JpaParkingQueryRepository implements ParkingQueryRepository {
    private final EntityManager entityManager;

    public JpaParkingQueryRepository(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public List<ParkingSummary> findByRegion(String regionCode) {
        return entityManager.createQuery("""
                select new dbp.parking.dto.ParkingSummary(p.id, p.name, p.capacity, p.occupied,
                    case when exists (select c.stationId from Charger c, ChargingStation s
                        where c.stationId = s.id and s.parkingId = p.id and c.status = '사용가능')
                    then true else false end)
                from ParkingLot p where p.regionCode = :regionCode order by p.id
                """, ParkingSummary.class)
                .setParameter("regionCode", regionCode)
                .getResultList();
    }
}

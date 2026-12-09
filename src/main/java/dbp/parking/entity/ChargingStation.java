package dbp.parking.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "전기차충전소")
public class ChargingStation {
    @Id
    @Column(name = "충전소_식별자")
    private String id;

    @Column(name = "주차장_식별자")
    private String parkingId;
}

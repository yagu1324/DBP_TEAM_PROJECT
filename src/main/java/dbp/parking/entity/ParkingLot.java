package dbp.parking.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "주차장")
public class ParkingLot {
    @Id
    @Column(name = "주차장_식별자")
    private String id;

    @Column(name = "지역_코드")
    private String regionCode;

    @Column(name = "주차장명")
    private String name;

    @Column(name = "총_주차_가능_면수")
    private int capacity;

    @Column(name = "현재_주차_중인_차량_수")
    private int occupied;
}

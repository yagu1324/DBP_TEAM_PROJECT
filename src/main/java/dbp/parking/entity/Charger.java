package dbp.parking.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

@Entity
@Table(name = "전기차충전기")
@IdClass(Charger.Key.class)
public class Charger {
    public record Key(String stationId, int number) implements java.io.Serializable {}

    @Id
    @Column(name = "충전소_식별자")
    private String stationId;

    @Id
    @Column(name = "충전기_번호")
    private int number;

    @Column(name = "상태")
    private String status;
}

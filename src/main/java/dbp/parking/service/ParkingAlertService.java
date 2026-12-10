package dbp.parking.service;

import dbp.parking.dto.ParkingAlert;
import dbp.parking.repository.ParkingAlertRepository;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class ParkingAlertService {
    private final ParkingAlertRepository repository;

    public ParkingAlertService(ParkingAlertRepository repository) {
        this.repository = repository;
    }

    public List<ParkingAlert> history() {
        return repository.findLatestFirst();
    }
}

package cl.duoc.rutaexpress.shipments.repository;

import cl.duoc.rutaexpress.shipments.model.ShipmentStatusHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ShipmentStatusHistoryRepository extends JpaRepository<ShipmentStatusHistory, Long> {
    List<ShipmentStatusHistory> findByShipmentIdOrderByChangedAtAsc(Long shipmentId);
}

package cl.duoc.rutaexpress.shipments.repository;

import cl.duoc.rutaexpress.shipments.model.Shipment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.List;

@Repository
public interface ShipmentRepository extends JpaRepository<Shipment, Long> {
    Optional<Shipment> findByTrackingCode(String trackingCode);

    List<Shipment> findByAssignedCourierEmailIgnoreCaseOrderByCreatedAtDesc(String assignedCourierEmail);
}

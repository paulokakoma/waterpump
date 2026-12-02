package com.waterpump.api.repository;
import com.waterpump.api.domain.entity.StockReservation;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*; import java.util.UUID;
public interface StockReservationRepository extends JpaRepository<StockReservation, UUID> {
  List<StockReservation> findByCompanyIdAndStatusOrderByCreatedAtDesc(UUID companyId, String status);
  List<StockReservation> findByOrderIdAndStatus(UUID orderId, String status);
}

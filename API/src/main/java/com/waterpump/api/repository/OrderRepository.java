package com.waterpump.api.repository;
import com.waterpump.api.domain.entity.Order;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*; import java.util.UUID;
import org.springframework.data.jpa.repository.Query; import org.springframework.data.repository.query.Param;
public interface OrderRepository extends JpaRepository<Order, UUID> {
  List<Order> findByCompanyIdOrderByCreatedAtDesc(UUID companyId);
  @Query("select distinct o from Order o left join fetch o.items i left join fetch i.product left join fetch o.customer where o.id=:id")
  Optional<Order> findWithItemsById(@Param("id") UUID id);
}

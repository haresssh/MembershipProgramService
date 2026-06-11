package hub.haresh.membership_program_service.repository;

import hub.haresh.membership_program_service.model.Order;
import hub.haresh.membership_program_service.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Repository
public interface OrderRepository extends JpaRepository<Order, UUID> {
    List<Order> findByUserAndOrderDateAfter(User user, LocalDateTime date);
}

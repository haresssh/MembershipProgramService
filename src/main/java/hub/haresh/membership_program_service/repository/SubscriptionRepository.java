package hub.haresh.membership_program_service.repository;

import hub.haresh.membership_program_service.model.Subscription;
import hub.haresh.membership_program_service.model.SubscriptionStatus;
import hub.haresh.membership_program_service.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface SubscriptionRepository extends JpaRepository<Subscription, UUID> {
    Optional<Subscription> findFirstByUserAndStatusOrderByEndDateDesc(User user, SubscriptionStatus status);
}

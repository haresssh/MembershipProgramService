package hub.haresh.membership_program_service.repository;

import hub.haresh.membership_program_service.model.Plan;
import hub.haresh.membership_program_service.model.PlanType;
import hub.haresh.membership_program_service.model.Tier;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PlanRepository extends JpaRepository<Plan, Integer> {
    Optional<Plan> findByPlanTypeAndTier(PlanType planType, Tier tier);
}

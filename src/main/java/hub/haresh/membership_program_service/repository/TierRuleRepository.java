package hub.haresh.membership_program_service.repository;

import hub.haresh.membership_program_service.model.Tier;
import hub.haresh.membership_program_service.model.TierRule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface TierRuleRepository extends JpaRepository<TierRule, Long> {
    Optional<TierRule> findByTargetTier(Tier targetTier);
}

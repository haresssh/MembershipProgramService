package hub.haresh.membership_program_service.repository;

import hub.haresh.membership_program_service.model.Tier;
import hub.haresh.membership_program_service.model.TierBenefit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TierBenefitRepository extends JpaRepository<TierBenefit, Long> {
    List<TierBenefit> findByTier(Tier tier);
}

package hub.haresh.membership_program_service.dto;

import hub.haresh.membership_program_service.model.Plan;
import hub.haresh.membership_program_service.model.Tier;
import hub.haresh.membership_program_service.model.TierBenefit;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class MembershipStatusDto {
    private UUID userId;
    private String userName;
    private String cohort;
    private Tier effectiveTier;
    private Plan currentPlan;
    private LocalDateTime subscriptionStartDate;
    private LocalDateTime subscriptionEndDate;
    private String subscriptionStatus;
    private List<TierBenefit> activeBenefits;
}

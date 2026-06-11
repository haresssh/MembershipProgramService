package hub.haresh.membership_program_service.service;

import hub.haresh.membership_program_service.dto.MembershipStatusDto;
import hub.haresh.membership_program_service.model.*;
import hub.haresh.membership_program_service.repository.PlanRepository;
import hub.haresh.membership_program_service.repository.SubscriptionRepository;
import hub.haresh.membership_program_service.repository.TierBenefitRepository;
import hub.haresh.membership_program_service.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class MembershipService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PlanRepository planRepository;

    @Autowired
    private SubscriptionRepository subscriptionRepository;

    @Autowired
    private TierBenefitRepository tierBenefitRepository;

    @Autowired
    private TierProgressionService tierProgressionService;

    public List<Plan> getAllPlans() {
        return planRepository.findAll();
    }

    @Transactional
    public Subscription subscribeUser(UUID userId, int planId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found with id: " + userId));

        Plan plan = planRepository.findById(planId)
                .orElseThrow(() -> new IllegalArgumentException("Plan not found with id: " + planId));

        // Deactivate any existing active subscriptions first
        Optional<Subscription> activeSubOpt = subscriptionRepository
                .findFirstByUserAndStatusOrderByEndDateDesc(user, SubscriptionStatus.ACTIVE);
        if (activeSubOpt.isPresent()) {
            Subscription activeSub = activeSubOpt.get();
            activeSub.setStatus(SubscriptionStatus.EXPIRED);
            subscriptionRepository.save(activeSub);
        }

        // Create new subscription
        Subscription subscription = new Subscription();
        subscription.setUser(user);
        subscription.setPlan(plan);
        subscription.setStartDate(LocalDateTime.now());
        subscription.setStatus(SubscriptionStatus.ACTIVE);

        LocalDateTime endDate = calculateEndDate(plan.getPlanType());
        subscription.setEndDate(endDate);

        subscriptionRepository.save(subscription);

        // Update user plan
        user.setPlan(plan);
        userRepository.save(user);

        // Evaluate effective tier based on base plan and metrics
        tierProgressionService.evaluateAndUpgradeTier(user);

        return subscription;
    }

    @Transactional
    public Subscription changePlan(UUID userId, int newPlanId) {
        // Change plan is basically subscribing to a new plan, which terminates the old one
        return subscribeUser(userId, newPlanId);
    }

    @Transactional
    public void cancelSubscription(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found with id: " + userId));

        Optional<Subscription> activeSubOpt = subscriptionRepository
                .findFirstByUserAndStatusOrderByEndDateDesc(user, SubscriptionStatus.ACTIVE);

        if (activeSubOpt.isPresent()) {
            Subscription activeSub = activeSubOpt.get();
            activeSub.setStatus(SubscriptionStatus.CANCELLED);
            activeSub.setCancelledAt(LocalDateTime.now());
            subscriptionRepository.save(activeSub);
        }

        // Remove plan from user
        user.setPlan(null);
        userRepository.save(user);

        // Re-evaluate tier (user will fall back to SILVER or whatever they earned via orders)
        tierProgressionService.evaluateAndUpgradeTier(user);
    }

    public MembershipStatusDto getMembershipStatus(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found with id: " + userId));

        Optional<Subscription> activeSubOpt = subscriptionRepository
                .findFirstByUserAndStatusOrderByEndDateDesc(user, SubscriptionStatus.ACTIVE);

        MembershipStatusDto dto = new MembershipStatusDto();
        dto.setUserId(user.getId());
        dto.setUserName(user.getName());
        dto.setCohort(user.getCohort());
        dto.setEffectiveTier(user.getEffectiveTier());

        if (activeSubOpt.isPresent()) {
            Subscription sub = activeSubOpt.get();
            dto.setCurrentPlan(sub.getPlan());
            dto.setSubscriptionStartDate(sub.getStartDate());
            dto.setSubscriptionEndDate(sub.getEndDate());
            dto.setSubscriptionStatus(sub.getStatus().name());
        } else {
            dto.setCurrentPlan(null);
            dto.setSubscriptionStartDate(null);
            dto.setSubscriptionEndDate(null);
            dto.setSubscriptionStatus("NONE");
        }

        // Get benefits of the current effective tier
        List<TierBenefit> benefits = tierBenefitRepository.findByTier(user.getEffectiveTier());
        dto.setActiveBenefits(benefits);

        return dto;
    }

    private LocalDateTime calculateEndDate(PlanType planType) {
        LocalDateTime now = LocalDateTime.now();
        switch (planType) {
            case MONTHLY:
                return now.plusMonths(1);
            case QUARTERLY:
                return now.plusMonths(3);
            case YEARLY:
                return now.plusYears(1);
            default:
                throw new IllegalArgumentException("Unknown PlanType: " + planType);
        }
    }
}

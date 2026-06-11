package hub.haresh.membership_program_service.service;

import hub.haresh.membership_program_service.model.Order;
import hub.haresh.membership_program_service.model.Tier;
import hub.haresh.membership_program_service.model.TierRule;
import hub.haresh.membership_program_service.model.User;
import hub.haresh.membership_program_service.repository.OrderRepository;
import hub.haresh.membership_program_service.repository.TierRuleRepository;
import hub.haresh.membership_program_service.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class TierProgressionService {

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private TierRuleRepository tierRuleRepository;

    @Autowired
    private UserRepository userRepository;

    @Transactional
    public void evaluateAndUpgradeTier(User user) {
        // 1. Get the base tier from the user's active plan subscription
        Tier baseTier = Tier.SILVER;
        if (user.getPlan() != null) {
            baseTier = user.getPlan().getTier();
        }

        // 2. Compute user metrics in the last 30 days
        LocalDateTime thirtyDaysAgo = LocalDateTime.now().minusDays(30);
        List<Order> recentOrders = orderRepository.findByUserAndOrderDateAfter(user, thirtyDaysAgo);

        int orderCount = recentOrders.size();
        double totalSpend = recentOrders.stream()
                .mapToDouble(Order::getFinalAmount)
                .sum();

        // 3. Evaluate earned tier based on rules
        Tier earnedTier = Tier.SILVER;

        // Check Platinum rules
        Optional<TierRule> platinumRuleOpt = tierRuleRepository.findByTargetTier(Tier.PLATINUM);
        if (platinumRuleOpt.isPresent() && matchesRule(user, orderCount, totalSpend, platinumRuleOpt.get())) {
            earnedTier = Tier.PLATINUM;
        } else {
            // Check Gold rules
            Optional<TierRule> goldRuleOpt = tierRuleRepository.findByTargetTier(Tier.GOLD);
            if (goldRuleOpt.isPresent() && matchesRule(user, orderCount, totalSpend, goldRuleOpt.get())) {
                earnedTier = Tier.GOLD;
            }
        }

        // 4. Set the effective tier to the max of base (paid) tier and earned (metrics) tier
        Tier newEffectiveTier = baseTier.ordinal() > earnedTier.ordinal() ? baseTier : earnedTier;

        // 5. Update user if the tier has changed
        if (user.getEffectiveTier() != newEffectiveTier) {
            user.setEffectiveTier(newEffectiveTier);
            userRepository.save(user);
        }
    }

    private boolean matchesRule(User user, int orderCount, double totalSpend, TierRule rule) {
        // If cohort criteria matches
        if (rule.getCohort() != null && !rule.getCohort().trim().isEmpty() && user.getCohort() != null) {
            String[] cohorts = rule.getCohort().split(",");
            for (String c : cohorts) {
                if (c.trim().equalsIgnoreCase(user.getCohort().trim())) {
                    return true;
                }
            }
        }

        // Check order count condition
        if (rule.getMinOrderCount() > 0 && orderCount >= rule.getMinOrderCount()) {
            return true;
        }

        // Check spend condition
        if (rule.getMinMonthlySpend() > 0 && totalSpend >= rule.getMinMonthlySpend()) {
            return true;
        }

        return false;
    }
}

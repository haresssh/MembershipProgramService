package hub.haresh.membership_program_service.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "tier_rules")
@Getter
@Setter
@NoArgsConstructor
public class TierRule {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "target_tier", nullable = false, unique = true)
    private Tier targetTier;

    @Column(name = "min_order_count")
    private int minOrderCount;

    @Column(name = "min_monthly_spend")
    private double minMonthlySpend;

    @Column(name = "cohort")
    private String cohort; // E.g., "VIP", "ELITE"
}

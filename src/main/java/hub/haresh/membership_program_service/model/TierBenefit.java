package hub.haresh.membership_program_service.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "tier_benefits")
@Getter
@Setter
@NoArgsConstructor
public class TierBenefit {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Tier tier;

    @Enumerated(EnumType.STRING)
    @Column(name = "benefit_type", nullable = false)
    private BenefitType benefitType;

    @Column(name = "discount_percentage")
    private double discountPercentage; // E.g., 5.0 for 5%

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "category_id")
    private Category category; // Optional: discount applies only to this category

    @Column(name = "min_order_value")
    private double minOrderValue; // Optional: e.g. free delivery on orders > $50
}

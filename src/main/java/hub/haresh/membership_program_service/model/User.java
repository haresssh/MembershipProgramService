package hub.haresh.membership_program_service.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

@Entity
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column
    private String name;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "plan_id")
    private Plan plan;

    @Column
    private String cohort;

    @Column(name = "effective_tier")
    @Enumerated(EnumType.STRING)
    private Tier effectiveTier = Tier.SILVER;

    @Version
    private Long version;
}

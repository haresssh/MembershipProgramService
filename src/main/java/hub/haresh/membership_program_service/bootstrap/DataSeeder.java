package hub.haresh.membership_program_service.bootstrap;

import hub.haresh.membership_program_service.model.*;
import hub.haresh.membership_program_service.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;

@Component
public class DataSeeder implements CommandLineRunner {

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private PlanRepository planRepository;

    @Autowired
    private TierBenefitRepository tierBenefitRepository;

    @Autowired
    private TierRuleRepository tierRuleRepository;

    @Override
    public void run(String... args) throws Exception {
        // Idempotency check: only seed if no plans exist yet
        if (planRepository.count() > 0) {
            return;
        }

        // 1. Seed Categories
        Category electronics = new Category();
        electronics.setName("Electronics");
        electronics = categoryRepository.save(electronics);

        Category apparel = new Category();
        apparel.setName("Apparel");
        apparel = categoryRepository.save(apparel);

        Category books = new Category();
        books.setName("Books");
        books = categoryRepository.save(books);

        // 2. Seed Products
        Product laptop = new Product();
        laptop.setName("Laptop");
        laptop.setPrice(1000.0);
        laptop.setCategory(electronics);
        productRepository.save(laptop);

        Product phone = new Product();
        phone.setName("Smartphone");
        phone.setPrice(500.0);
        phone.setCategory(electronics);
        productRepository.save(phone);

        Product tShirt = new Product();
        tShirt.setName("T-Shirt");
        tShirt.setPrice(20.0);
        tShirt.setCategory(apparel);
        productRepository.save(tShirt);

        Product jeans = new Product();
        jeans.setName("Jeans");
        jeans.setPrice(50.0);
        jeans.setCategory(apparel);
        productRepository.save(jeans);

        Product javaBook = new Product();
        javaBook.setName("Java Programming Guide");
        javaBook.setPrice(45.0);
        javaBook.setCategory(books);
        productRepository.save(javaBook);

        // 3. Seed Membership Plans
        List<Plan> plans = Arrays.asList(
                createPlan(PlanType.MONTHLY, Tier.SILVER, 10.0),
                createPlan(PlanType.MONTHLY, Tier.GOLD, 20.0),
                createPlan(PlanType.MONTHLY, Tier.PLATINUM, 30.0),
                createPlan(PlanType.QUARTERLY, Tier.SILVER, 25.0),
                createPlan(PlanType.QUARTERLY, Tier.GOLD, 50.0),
                createPlan(PlanType.QUARTERLY, Tier.PLATINUM, 75.0),
                createPlan(PlanType.YEARLY, Tier.SILVER, 90.0),
                createPlan(PlanType.YEARLY, Tier.GOLD, 180.0),
                createPlan(PlanType.YEARLY, Tier.PLATINUM, 270.0)
        );
        planRepository.saveAll(plans);

        // 4. Seed Tier Benefits
        // Silver: Free delivery on orders >= $50.0
        TierBenefit silverDelivery = new TierBenefit();
        silverDelivery.setTier(Tier.SILVER);
        silverDelivery.setBenefitType(BenefitType.FREE_DELIVERY);
        silverDelivery.setMinOrderValue(50.0);
        tierBenefitRepository.save(silverDelivery);

        // Gold: Free delivery on all orders + 5% discount on Electronics
        TierBenefit goldDelivery = new TierBenefit();
        goldDelivery.setTier(Tier.GOLD);
        goldDelivery.setBenefitType(BenefitType.FREE_DELIVERY);
        goldDelivery.setMinOrderValue(0.0);
        tierBenefitRepository.save(goldDelivery);

        TierBenefit goldElectronics = new TierBenefit();
        goldElectronics.setTier(Tier.GOLD);
        goldElectronics.setBenefitType(BenefitType.PERCENT_DISCOUNT);
        goldElectronics.setDiscountPercentage(5.0);
        goldElectronics.setCategory(electronics);
        tierBenefitRepository.save(goldElectronics);

        // Platinum: Free delivery on all orders + 10% discount on Electronics + 15% discount on Apparel + Priority Support
        TierBenefit platDelivery = new TierBenefit();
        platDelivery.setTier(Tier.PLATINUM);
        platDelivery.setBenefitType(BenefitType.FREE_DELIVERY);
        platDelivery.setMinOrderValue(0.0);
        tierBenefitRepository.save(platDelivery);

        TierBenefit platElectronics = new TierBenefit();
        platElectronics.setTier(Tier.PLATINUM);
        platElectronics.setBenefitType(BenefitType.PERCENT_DISCOUNT);
        platElectronics.setDiscountPercentage(10.0);
        platElectronics.setCategory(electronics);
        tierBenefitRepository.save(platElectronics);

        TierBenefit platApparel = new TierBenefit();
        platApparel.setTier(Tier.PLATINUM);
        platApparel.setBenefitType(BenefitType.PERCENT_DISCOUNT);
        platApparel.setDiscountPercentage(15.0);
        platApparel.setCategory(apparel);
        tierBenefitRepository.save(platApparel);

        TierBenefit platPriority = new TierBenefit();
        platPriority.setTier(Tier.PLATINUM);
        platPriority.setBenefitType(BenefitType.PRIORITY_SUPPORT);
        tierBenefitRepository.save(platPriority);

        // 5. Seed Tier Rules for progression
        TierRule goldRule = new TierRule();
        goldRule.setTargetTier(Tier.GOLD);
        goldRule.setMinOrderCount(5);
        goldRule.setMinMonthlySpend(200.0);
        goldRule.setCohort("VIP");
        tierRuleRepository.save(goldRule);

        TierRule platRule = new TierRule();
        platRule.setTargetTier(Tier.PLATINUM);
        platRule.setMinOrderCount(10);
        platRule.setMinMonthlySpend(500.0);
        platRule.setCohort("ELITE");
        tierRuleRepository.save(platRule);
    }

    private Plan createPlan(PlanType type, Tier tier, double price) {
        Plan plan = new Plan();
        plan.setPlanType(type);
        plan.setTier(tier);
        plan.setPrice(price);
        return plan;
    }
}

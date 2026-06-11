package hub.haresh.membership_program_service;

import hub.haresh.membership_program_service.dto.CheckoutCalculationDto;
import hub.haresh.membership_program_service.dto.MembershipStatusDto;
import hub.haresh.membership_program_service.dto.OrderItemDto;
import hub.haresh.membership_program_service.model.*;
import hub.haresh.membership_program_service.repository.*;
import hub.haresh.membership_program_service.service.MembershipService;
import hub.haresh.membership_program_service.service.OrderService;
import hub.haresh.membership_program_service.service.TierProgressionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.TransactionSystemException;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@AutoConfigureMockMvc
public class MembershipProgramServiceIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PlanRepository planRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private SubscriptionRepository subscriptionRepository;

    @Autowired
    private MembershipService membershipService;

    @Autowired
    private OrderService orderService;

    @Autowired
    private TierProgressionService tierProgressionService;

    private User testUser;
    private Product laptop;
    private Product tShirt;
    private Product javaBook;
    private Plan monthlySilver;
    private Plan monthlyGold;

    @BeforeEach
    public void setup() {
        // Clear old database state to ensure test independence
        orderRepository.deleteAll();
        subscriptionRepository.deleteAll();
        userRepository.deleteAll();

        // Create test user
        testUser = new User();
        testUser.setName("John Doe");
        testUser.setCohort("REGULAR");
        testUser.setEffectiveTier(Tier.SILVER);
        testUser = userRepository.save(testUser);

        // Fetch products and plans (pre-seeded by DataSeeder)
        laptop = productRepository.findAll().stream()
                .filter(p -> p.getName().equalsIgnoreCase("Laptop"))
                .findFirst().orElseThrow();

        tShirt = productRepository.findAll().stream()
                .filter(p -> p.getName().equalsIgnoreCase("T-Shirt"))
                .findFirst().orElseThrow();

        javaBook = productRepository.findAll().stream()
                .filter(p -> p.getName().equalsIgnoreCase("Java Programming Guide"))
                .findFirst().orElseThrow();

        monthlySilver = planRepository.findAll().stream()
                .filter(p -> p.getPlanType() == PlanType.MONTHLY && p.getTier() == Tier.SILVER)
                .findFirst().orElseThrow();

        monthlyGold = planRepository.findAll().stream()
                .filter(p -> p.getPlanType() == PlanType.MONTHLY && p.getTier() == Tier.GOLD)
                .findFirst().orElseThrow();
    }

    @Test
    public void testSubscriptionFlows() {
        // 1. Subscribe to Monthly Silver
        Subscription sub = membershipService.subscribeUser(testUser.getId(), monthlySilver.getId());
        assertNotNull(sub);
        assertEquals(SubscriptionStatus.ACTIVE, sub.getStatus());
        assertEquals(monthlySilver.getId(), sub.getPlan().getId());

        // Refresh user from DB
        User updatedUser = userRepository.findById(testUser.getId()).orElseThrow();
        assertEquals(monthlySilver.getId(), updatedUser.getPlan().getId());
        assertEquals(Tier.SILVER, updatedUser.getEffectiveTier());

        // 2. Change plan (Upgrade to Monthly Gold)
        Subscription upgradedSub = membershipService.changePlan(testUser.getId(), monthlyGold.getId());
        assertNotNull(upgradedSub);
        assertEquals(SubscriptionStatus.ACTIVE, upgradedSub.getStatus());
        assertEquals(monthlyGold.getId(), upgradedSub.getPlan().getId());

        // Old subscription should be marked EXPIRED/CANCELLED/inactive
        Subscription oldSub = subscriptionRepository.findById(sub.getId()).orElseThrow();
        assertEquals(SubscriptionStatus.EXPIRED, oldSub.getStatus());

        // Refresh user from DB
        updatedUser = userRepository.findById(testUser.getId()).orElseThrow();
        assertEquals(monthlyGold.getId(), updatedUser.getPlan().getId());
        assertEquals(Tier.GOLD, updatedUser.getEffectiveTier()); // Effective tier should be GOLD now

        // 3. Get Membership Status DTO
        MembershipStatusDto status = membershipService.getMembershipStatus(testUser.getId());
        assertEquals(Tier.GOLD, status.getEffectiveTier());
        assertEquals(monthlyGold.getId(), status.getCurrentPlan().getId());
        assertTrue(status.getActiveBenefits().stream().anyMatch(b -> b.getBenefitType() == BenefitType.FREE_DELIVERY));

        // 4. Cancel Subscription
        membershipService.cancelSubscription(testUser.getId());
        updatedUser = userRepository.findById(testUser.getId()).orElseThrow();
        assertNull(updatedUser.getPlan());
        assertEquals(Tier.SILVER, updatedUser.getEffectiveTier()); // Resets to SILVER as subscription is cancelled and user has no order history

        Subscription cancelledSub = subscriptionRepository.findById(upgradedSub.getId()).orElseThrow();
        assertEquals(SubscriptionStatus.CANCELLED, cancelledSub.getStatus());
    }

    @Test
    public void testCheckoutDiscountsAndFreeDelivery() {
        // --- CASE 1: Default User (SILVER, no subscription) ---
        // Cart: 1 T-Shirt ($20.0), Total is $20.0
        // Delivery fee should be $5.0 because SILVER requires min order value of $50.0 for free delivery
        List<OrderItemDto> cart = List.of(new OrderItemDto(tShirt.getId(), 1));
        CheckoutCalculationDto calc = orderService.calculateCheckout(testUser.getId(), cart);

        assertEquals(20.0, calc.getOriginalTotal());
        assertEquals(0.0, calc.getDiscount());
        assertEquals(5.0, calc.getDeliveryFee());
        assertEquals(25.0, calc.getFinalTotal());

        // Cart: 1 Laptop ($1000.0) -> >= $50.0 so delivery fee = 0
        List<OrderItemDto> largeCart = List.of(new OrderItemDto(laptop.getId(), 1));
        calc = orderService.calculateCheckout(testUser.getId(), largeCart);
        assertEquals(1000.0, calc.getOriginalTotal());
        assertEquals(0.0, calc.getDiscount());
        assertEquals(0.0, calc.getDeliveryFee()); // Silver Free Delivery threshold met ($50)

        // --- CASE 2: Subscribe to Gold (gives 5% off Electronics, free delivery on all orders) ---
        membershipService.subscribeUser(testUser.getId(), monthlyGold.getId());

        // Cart: 1 Laptop ($1000.0) -> Category: Electronics. 5% discount = $50.0. Delivery fee = 0.
        calc = orderService.calculateCheckout(testUser.getId(), largeCart);
        assertEquals(1000.0, calc.getOriginalTotal());
        assertEquals(50.0, calc.getDiscount()); // 5% of 1000
        assertEquals(0.0, calc.getDeliveryFee()); // Free delivery for Gold
        assertEquals(950.0, calc.getFinalTotal());

        // Cart: 1 Laptop ($1000.0) + 1 T-Shirt ($20) -> Electronics discount (5% of 1000 = $50). Apparel (T-shirt) no discount.
        List<OrderItemDto> mixedCart = List.of(
                new OrderItemDto(laptop.getId(), 1),
                new OrderItemDto(tShirt.getId(), 1)
        );
        calc = orderService.calculateCheckout(testUser.getId(), mixedCart);
        assertEquals(1020.0, calc.getOriginalTotal());
        assertEquals(50.0, calc.getDiscount());
        assertEquals(970.0, calc.getFinalTotal());
    }

    @Test
    public void testDynamicTierProgression() {
        // Start as regular user, no active plan (effectiveTier = SILVER)
        User user = userRepository.findById(testUser.getId()).orElseThrow();
        assertEquals(Tier.SILVER, user.getEffectiveTier());

        // Let's place 1 order of 1 Laptop ($1000.0) -> should upgrade to PLATINUM immediately due to spend (>= $500)
        List<OrderItemDto> cart = List.of(new OrderItemDto(laptop.getId(), 1));
        Order order1 = orderService.placeOrder(user.getId(), cart);
        assertNotNull(order1);

        user = userRepository.findById(user.getId()).orElseThrow();
        assertEquals(Tier.PLATINUM, user.getEffectiveTier()); // Upgraded directly to PLATINUM!
    }

    @Test
    public void testDynamicTierProgressionStepByStep() {
        User user = userRepository.findById(testUser.getId()).orElseThrow();
        assertEquals(Tier.SILVER, user.getEffectiveTier());

        // Place 4 orders of 1 T-Shirt ($20 each) -> total spend $80, order count 4. No upgrade.
        List<OrderItemDto> cart = List.of(new OrderItemDto(tShirt.getId(), 1));
        for (int i = 0; i < 4; i++) {
            orderService.placeOrder(user.getId(), cart);
        }

        user = userRepository.findById(user.getId()).orElseThrow();
        assertEquals(Tier.SILVER, user.getEffectiveTier()); // Still Silver

        // Place 5th order of T-shirt -> total spend $100, order count 5. Meets Gold rule (minOrderCount = 5).
        orderService.placeOrder(user.getId(), cart);
        user = userRepository.findById(user.getId()).orElseThrow();
        assertEquals(Tier.GOLD, user.getEffectiveTier()); // Upgraded to GOLD!

        // Place 4 more orders -> count 9. Still GOLD.
        for (int i = 0; i < 4; i++) {
            orderService.placeOrder(user.getId(), cart);
        }
        user = userRepository.findById(user.getId()).orElseThrow();
        assertEquals(Tier.GOLD, user.getEffectiveTier());

        // Place 10th order -> count 10. Meets Platinum rule (minOrderCount = 10).
        orderService.placeOrder(user.getId(), cart);
        user = userRepository.findById(user.getId()).orElseThrow();
        assertEquals(Tier.PLATINUM, user.getEffectiveTier()); // Upgraded to PLATINUM!
    }

    @Test
    public void testCohortAutoProgression() {
        // Set user cohort to VIP (should get GOLD automatically on evaluation)
        User user = userRepository.findById(testUser.getId()).orElseThrow();
        user.setCohort("VIP");
        userRepository.save(user);

        // Place a small order of 1 T-shirt (spend $20, count 1)
        List<OrderItemDto> cart = List.of(new OrderItemDto(tShirt.getId(), 1));
        orderService.placeOrder(user.getId(), cart);

        user = userRepository.findById(user.getId()).orElseThrow();
        assertEquals(Tier.GOLD, user.getEffectiveTier()); // Upgraded to GOLD due to cohort VIP!

        // Now set user cohort to ELITE (should get PLATINUM automatically on evaluation)
        user.setCohort("ELITE");
        userRepository.save(user);

        orderService.placeOrder(user.getId(), cart);
        user = userRepository.findById(user.getId()).orElseThrow();
        assertEquals(Tier.PLATINUM, user.getEffectiveTier()); // Upgraded to PLATINUM due to cohort ELITE!
    }

    @Test
    public void testConcurrencySafeOrderPlacement() throws InterruptedException {
        // We will place 15 orders concurrently for the same user.
        // Each order is 1 T-Shirt.
        // We use Optimistic Locking. In case of concurrent updates, some transactions might fail with ObjectOptimisticLockingFailureException/StaleObjectStateException.
        // Let's use retry logic or check how it responds.
        // Under optimistic locking, concurrent updates to the User entity (via evaluateAndUpgradeTier saving the user) will fail.
        // To handle this, we want to verify that when concurrent orders are placed:
        // - Orders themselves are saved (Order table does not have version issues because each order is a new insert).
        // - The user's effective tier is eventually evaluated correctly.
        // Let's place orders concurrently and catch any locking exceptions.
        final UUID userId = testUser.getId();
        int threadCount = 10;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch latch = new CountDownLatch(1);
        List<Future<Order>> futures = new ArrayList<>();

        List<OrderItemDto> cart = List.of(new OrderItemDto(tShirt.getId(), 1));

        for (int i = 0; i < threadCount; i++) {
            futures.add(executor.submit(() -> {
                try {
                    latch.await(); // wait for start signal
                    return orderService.placeOrder(userId, cart);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }));
        }

        latch.countDown(); // start all threads
        executor.shutdown();
        executor.awaitTermination(10, TimeUnit.SECONDS);

        int successfulOrders = 0;
        int failedOrders = 0;
        for (Future<Order> future : futures) {
            try {
                future.get();
                successfulOrders++;
            } catch (ExecutionException e) {
                failedOrders++;
            }
        }

        System.out.println("Successful concurrent orders: " + successfulOrders);
        System.out.println("Failed concurrent orders (due to lock conflicts): " + failedOrders);

        // Total orders in DB should match successfulOrders
        User user = userRepository.findById(userId).orElseThrow();
        List<Order> savedOrders = orderRepository.findByUserAndOrderDateAfter(user, LocalDateTime.now().minusDays(1));
        assertEquals(successfulOrders, savedOrders.size());

        // Re-evaluate tier progression to ensure it matches the final correct state after concurrency
        tierProgressionService.evaluateAndUpgradeTier(user);
        user = userRepository.findById(userId).orElseThrow();
        
        // Let's assert user tier is correct based on the number of successful orders
        // Gold: 5 successful orders
        // Platinum: 10 successful orders
        if (successfulOrders >= 10) {
            assertEquals(Tier.PLATINUM, user.getEffectiveTier());
        } else if (successfulOrders >= 5) {
            assertEquals(Tier.GOLD, user.getEffectiveTier());
        } else {
            assertEquals(Tier.SILVER, user.getEffectiveTier());
        }
    }

    @Test
    public void testGlobalExceptionHandler() throws Exception {
        UUID randomId = UUID.randomUUID();
        
        mockMvc.perform(get("/api/membership/status/" + randomId))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("User not found with id: " + randomId))
                .andExpect(jsonPath("$.path").value("/api/membership/status/" + randomId))
                .andExpect(jsonPath("$.timestamp").exists());
    }
}

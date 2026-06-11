package hub.haresh.membership_program_service.service;

import hub.haresh.membership_program_service.dto.CheckoutCalculationDto;
import hub.haresh.membership_program_service.dto.OrderItemDto;
import hub.haresh.membership_program_service.model.*;
import hub.haresh.membership_program_service.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class OrderService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private TierBenefitRepository tierBenefitRepository;

    @Autowired
    private TierProgressionService tierProgressionService;

    private static final double DEFAULT_DELIVERY_FEE = 5.0;

    @Transactional(readOnly = true)
    public CheckoutCalculationDto calculateCheckout(UUID userId, List<OrderItemDto> itemsDto) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found with id: " + userId));

        double originalTotal = 0.0;
        double discount = 0.0;
        double deliveryFee = DEFAULT_DELIVERY_FEE;
        List<String> appliedBenefits = new ArrayList<>();

        // 1. Calculate original total and category-specific discounts
        List<TierBenefit> activeBenefits = tierBenefitRepository.findByTier(user.getEffectiveTier());

        for (OrderItemDto dto : itemsDto) {
            Product product = productRepository.findById(dto.getProductId())
                    .orElseThrow(() -> new IllegalArgumentException("Product not found with id: " + dto.getProductId()));

            double itemTotal = product.getPrice() * dto.getQuantity();
            originalTotal += itemTotal;

            // Check if category-specific percentage discount applies
            double maxItemDiscountPercent = 0.0;
            for (TierBenefit benefit : activeBenefits) {
                if (benefit.getBenefitType() == BenefitType.PERCENT_DISCOUNT && benefit.getCategory() != null) {
                    if (product.getCategory() != null && product.getCategory().getId().equals(benefit.getCategory().getId())) {
                        maxItemDiscountPercent = Math.max(maxItemDiscountPercent, benefit.getDiscountPercentage());
                    }
                }
            }

            if (maxItemDiscountPercent > 0.0) {
                double itemDiscount = itemTotal * (maxItemDiscountPercent / 100.0);
                discount += itemDiscount;
                appliedBenefits.add(String.format("%s%% off on Category: %s (Saved $%.2f)", 
                        maxItemDiscountPercent, product.getCategory().getName(), itemDiscount));
            }
        }

        // 2. Check for general/cart-wide percentage discounts
        double generalDiscountPercent = 0.0;
        for (TierBenefit benefit : activeBenefits) {
            if (benefit.getBenefitType() == BenefitType.PERCENT_DISCOUNT && benefit.getCategory() == null) {
                generalDiscountPercent = Math.max(generalDiscountPercent, benefit.getDiscountPercentage());
            }
        }

        if (generalDiscountPercent > 0.0) {
            // Apply to the remaining value or the original total? Let's apply to original total of non-discounted items or the whole cart.
            // A standard way is applying general discount on the entire cart total.
            double generalDiscount = originalTotal * (generalDiscountPercent / 100.0);
            discount += generalDiscount;
            appliedBenefits.add(String.format("%s%% off cart total (Saved $%.2f)", generalDiscountPercent, generalDiscount));
        }

        // 3. Check for Free Delivery benefits
        boolean freeDeliveryEligible = false;
        for (TierBenefit benefit : activeBenefits) {
            if (benefit.getBenefitType() == BenefitType.FREE_DELIVERY) {
                if (benefit.getMinOrderValue() == 0.0 || originalTotal >= benefit.getMinOrderValue()) {
                    freeDeliveryEligible = true;
                    break;
                }
            }
        }

        if (freeDeliveryEligible) {
            deliveryFee = 0.0;
            appliedBenefits.add("Free Delivery applied");
        }

        double finalTotal = originalTotal - discount + deliveryFee;
        if (finalTotal < 0.0) {
            finalTotal = 0.0;
        }

        return new CheckoutCalculationDto(originalTotal, discount, deliveryFee, finalTotal, appliedBenefits);
    }

    @Transactional
    public Order placeOrder(UUID userId, List<OrderItemDto> itemsDto) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found with id: " + userId));

        if (itemsDto.isEmpty()) {
            throw new IllegalArgumentException("Order cannot be empty.");
        }

        // Calculate checkout totals
        CheckoutCalculationDto calc = calculateCheckout(userId, itemsDto);

        Order order = new Order();
        order.setUser(user);
        order.setOrderDate(LocalDateTime.now());
        order.setTotalAmount(calc.getOriginalTotal());
        order.setDiscountAmount(calc.getDiscount());
        order.setFinalAmount(calc.getFinalTotal());

        List<OrderItem> orderItems = new ArrayList<>();
        for (OrderItemDto dto : itemsDto) {
            Product product = productRepository.findById(dto.getProductId())
                    .orElseThrow(() -> new IllegalArgumentException("Product not found with id: " + dto.getProductId()));

            OrderItem item = new OrderItem();
            item.setOrder(order);
            item.setProduct(product);
            item.setQuantity(dto.getQuantity());
            item.setPrice(product.getPrice());
            orderItems.add(item);
        }

        order.setItems(orderItems);
        orderRepository.save(order);

        // Evaluate tier progression for the user
        tierProgressionService.evaluateAndUpgradeTier(user);

        return order;
    }
}

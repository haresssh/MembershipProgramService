package hub.haresh.membership_program_service.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CheckoutCalculationDto {
    private double originalTotal;
    private double discount;
    private double deliveryFee;
    private double finalTotal;
    private List<String> appliedBenefits;
}

package hub.haresh.membership_program_service.controller;

import hub.haresh.membership_program_service.dto.CheckoutCalculationDto;
import hub.haresh.membership_program_service.dto.CheckoutRequestDto;
import hub.haresh.membership_program_service.model.Order;
import hub.haresh.membership_program_service.service.OrderService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/checkout")
public class CheckoutController {

    @Autowired
    private OrderService orderService;

    @PostMapping("/calculate")
    public ResponseEntity<CheckoutCalculationDto> calculateCheckout(@RequestBody CheckoutRequestDto request) {
        CheckoutCalculationDto calculation = orderService.calculateCheckout(request.getUserId(), request.getItems());
        return ResponseEntity.ok(calculation);
    }

    @PostMapping("/order")
    public ResponseEntity<Order> placeOrder(@RequestBody CheckoutRequestDto request) {
        Order order = orderService.placeOrder(request.getUserId(), request.getItems());
        return ResponseEntity.ok(order);
    }
}

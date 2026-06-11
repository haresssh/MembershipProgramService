package hub.haresh.membership_program_service.controller;

import hub.haresh.membership_program_service.dto.CancelSubscriptionRequestDto;
import hub.haresh.membership_program_service.dto.ChangePlanRequestDto;
import hub.haresh.membership_program_service.dto.MembershipStatusDto;
import hub.haresh.membership_program_service.dto.SubscribeRequestDto;
import hub.haresh.membership_program_service.model.Plan;
import hub.haresh.membership_program_service.model.Subscription;
import hub.haresh.membership_program_service.service.MembershipService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/membership")
public class MembershipController {

    @Autowired
    private MembershipService membershipService;

    @GetMapping("/plans")
    public ResponseEntity<List<Plan>> getAllPlans() {
        return ResponseEntity.ok(membershipService.getAllPlans());
    }

    @PostMapping("/subscribe")
    public ResponseEntity<Subscription> subscribeUser(@RequestBody SubscribeRequestDto request) {
        Subscription subscription = membershipService.subscribeUser(request.getUserId(), request.getPlanId());
        return ResponseEntity.ok(subscription);
    }

    @PostMapping("/change-plan")
    public ResponseEntity<Subscription> changePlan(@RequestBody ChangePlanRequestDto request) {
        Subscription subscription = membershipService.changePlan(request.getUserId(), request.getNewPlanId());
        return ResponseEntity.ok(subscription);
    }

    @PostMapping("/cancel")
    public ResponseEntity<String> cancelSubscription(@RequestBody CancelSubscriptionRequestDto request) {
        membershipService.cancelSubscription(request.getUserId());
        return ResponseEntity.ok().body("Subscription cancelled successfully.");
    }

    @GetMapping("/status/{userId}")
    public ResponseEntity<MembershipStatusDto> getMembershipStatus(@PathVariable UUID userId) {
        MembershipStatusDto status = membershipService.getMembershipStatus(userId);
        return ResponseEntity.ok(status);
    }
}

package com.openalpha.controllers;

import com.openalpha.config.RequiresSubscription;
import com.openalpha.dto.DcfRequest;
import com.openalpha.dto.DcfResponse;
import com.openalpha.models.SubscriptionTier;
import com.openalpha.services.DcfValuationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/valuation")
@PreAuthorize("isAuthenticated()")
@RequiredArgsConstructor
@Slf4j
public class ValuationController {

    private final DcfValuationService dcfValuationService;

    /**
     * Performs a Discounted Cash Flow (DCF) valuation for the specified stock.
     * Requires a PRO or ENTERPRISE subscription.
     *
     * @param request the DCF parameters (ticker, growth rates, discount rate, forecast years)
     * @return 200 OK with DcfResponse containing intrinsic value, margin of safety, and projections
     */
    @PostMapping("/dcf")
    @RequiresSubscription(minimum = SubscriptionTier.PRO)
    public ResponseEntity<DcfResponse> runDcfValuation(@Valid @RequestBody DcfRequest request) {
        log.info("POST /valuation/dcf - ticker={}, growth={}, discount={}, years={}",
                request.ticker(), request.revenueGrowthRate(),
                request.discountRate(), request.forecastYears());
        DcfResponse response = dcfValuationService.calculateDcf(request);
        return ResponseEntity.ok(response);
    }
}

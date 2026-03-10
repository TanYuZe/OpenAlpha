package com.openalpha.controllers;

import com.openalpha.config.RequiresSubscription;
import com.openalpha.dto.AiAnalysisResponse;
import com.openalpha.models.SubscriptionTier;
import com.openalpha.services.AiAnalysisService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/ai")
@PreAuthorize("isAuthenticated()")
@RequiredArgsConstructor
@Slf4j
public class AiAnalysisController {

    private final AiAnalysisService aiAnalysisService;

    /**
     * Performs a comprehensive rule-based AI analysis of the specified stock.
     * Requires a PRO or ENTERPRISE subscription.
     *
     * @param ticker the stock ticker symbol to analyse (e.g. AAPL)
     * @return 200 OK with AiAnalysisResponse containing scores and narrative
     */
    @PostMapping("/analyze/{ticker}")
    @RequiresSubscription(minimum = SubscriptionTier.PRO)
    public ResponseEntity<AiAnalysisResponse> analyzeStock(@PathVariable String ticker) {
        log.info("POST /ai/analyze/{}", ticker);
        AiAnalysisResponse response = aiAnalysisService.analyzeStock(ticker);
        return ResponseEntity.ok(response);
    }
}

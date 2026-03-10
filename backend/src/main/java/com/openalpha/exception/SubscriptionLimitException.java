package com.openalpha.exception;

import org.springframework.http.HttpStatus;

public class SubscriptionLimitException extends OpenAlphaException {

    public SubscriptionLimitException(String message) {
        super(message, HttpStatus.PAYMENT_REQUIRED);
    }

    public SubscriptionLimitException(String requiredTier, String currentTier) {
        super(String.format(
                "This feature requires a %s subscription. Your current plan is %s. Please upgrade to continue.",
                requiredTier, currentTier
        ), HttpStatus.PAYMENT_REQUIRED);
    }
}

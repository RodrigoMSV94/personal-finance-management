package com.personalfinancemanagement.application.futurepurchase;

import java.math.BigDecimal;
import java.time.Instant;

public record FuturePurchase(Long id, String name, BigDecimal estimatedPrice, FuturePurchasePriority priority,
                             String notes, boolean addedToCanvas, Instant createdAt) {
}

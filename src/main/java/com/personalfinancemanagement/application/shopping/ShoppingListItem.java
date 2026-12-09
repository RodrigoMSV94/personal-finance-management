package com.personalfinancemanagement.application.shopping;

import java.math.BigDecimal;

public record ShoppingListItem(Long id, String name, BigDecimal quantity, BigDecimal unitPrice,
                               String storeName, String notes, boolean purchased, Long movementId) {
    public BigDecimal total() {
        return unitPrice == null ? BigDecimal.ZERO : quantity.multiply(unitPrice).setScale(2, java.math.RoundingMode.HALF_UP);
    }
}

package com.personalfinancemanagement.application.shopping;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ShoppingListItemTest {
    @Test
    void totalMultipliesQuantityByUnitPriceAndRoundsToCents() {
        ShoppingListItem item = new ShoppingListItem(null, "Producto", new BigDecimal("2"),
                new BigDecimal("1.98"), null, null, false, null);

        assertEquals(new BigDecimal("3.96"), item.total());
    }

    @Test
    void totalIsZeroWhenUnitPriceIsNotSet() {
        ShoppingListItem item = new ShoppingListItem(null, "Producto", new BigDecimal("3"),
                null, null, null, false, null);

        assertEquals(BigDecimal.ZERO, item.total());
    }
}

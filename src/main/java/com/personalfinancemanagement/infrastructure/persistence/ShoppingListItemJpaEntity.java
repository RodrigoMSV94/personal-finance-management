package com.personalfinancemanagement.infrastructure.persistence;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "shopping_list_items")
@Getter
@Setter
@NoArgsConstructor
public class ShoppingListItemJpaEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "shopping_list_id", nullable = false)
    private ShoppingListJpaEntity shoppingList;
    @Column(name = "product_name", nullable = false, length = 120)
    private String productName;
    @Column(name = "planned_quantity", nullable = false, precision = 12, scale = 3)
    private BigDecimal quantity;
    @Column(name = "unit_price", precision = 14, scale = 2)
    private BigDecimal unitPrice;
    @Column(name = "store_name", length = 120)
    private String storeName;
    @Column(length = 500)
    private String notes;
    @Column(nullable = false)
    private boolean purchased;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "movement_id", unique = true)
    private FinancialMovementJpaEntity movement;
}

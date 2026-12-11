package com.personalfinancemanagement.infrastructure.persistence;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "shopping_lists")
@Getter
@Setter
@NoArgsConstructor
public class ShoppingListJpaEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserJpaEntity user;
    @Column(name = "list_year", nullable = false)
    private int year;
    @Column(name = "list_month", nullable = false)
    private int month;
    @Column(name = "include_purchased_as_variable", nullable = false)
    private boolean includePurchasedAsVariable;
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "aggregate_movement_id", unique = true)
    private FinancialMovementJpaEntity aggregateMovement;
}

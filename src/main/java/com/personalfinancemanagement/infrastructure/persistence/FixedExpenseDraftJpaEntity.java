package com.personalfinancemanagement.infrastructure.persistence;

import jakarta.persistence.*;
import com.personalfinancemanagement.domain.movement.ExpenseType;
import com.personalfinancemanagement.domain.movement.MovementType;
import com.personalfinancemanagement.domain.movement.PaymentMethod;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "fixed_expense_drafts")
@Getter
@Setter
@NoArgsConstructor
public class FixedExpenseDraftJpaEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserJpaEntity user;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "template_id")
    private FixedExpenseTemplateJpaEntity template;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private CategoryJpaEntity category;
    @Column(name = "draft_year", nullable = false)
    private int year;
    @Column(name = "draft_month", nullable = false)
    private int month;
    @Column(nullable = false, length = 160)
    private String description;
    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal amount;
    @Enumerated(EnumType.STRING)
    @Column(name = "movement_type", nullable = false, length = 10)
    private MovementType movementType = MovementType.EXPENSE;
    @Enumerated(EnumType.STRING)
    @Column(name = "expense_type", length = 16)
    private ExpenseType expenseType;
    @Enumerated(EnumType.STRING)
    @Column(name = "payment_method", length = 24)
    private PaymentMethod paymentMethod;
    @Column(length = 1000)
    private String notes;
    @Column(nullable = false)
    private boolean active = true;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "movement_id", unique = true)
    private FinancialMovementJpaEntity movement;
}

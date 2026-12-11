package com.personalfinancemanagement.infrastructure.persistence;

import com.personalfinancemanagement.domain.loan.LoanDirection;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "loans")
@Getter
@Setter
@NoArgsConstructor
public class LoanJpaEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserJpaEntity user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private LoanDirection direction;

    @Column(name = "person_name", nullable = false, length = 120)
    private String personName;

    @Column(name = "initial_principal", nullable = false, precision = 14, scale = 2)
    private BigDecimal amount;

    @Column(name = "installment_count", nullable = false)
    private int installments;

    @Column(name = "loan_date", nullable = false)
    private LocalDate loanDate;

    @Column(nullable = false, length = 160)
    private String description;

    @Column(length = 1000)
    private String notes;

    @Column(nullable = false)
    private boolean settled;
}

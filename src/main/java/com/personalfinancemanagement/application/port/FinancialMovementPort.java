package com.personalfinancemanagement.application.port;

import com.personalfinancemanagement.domain.movement.FinancialMovement;
import com.personalfinancemanagement.domain.movement.ExpenseType;
import com.personalfinancemanagement.domain.movement.MovementType;
import com.personalfinancemanagement.domain.movement.PaymentMethod;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface FinancialMovementPort {
    FinancialMovement save(FinancialMovement movement);

    Optional<FinancialMovement> findByIdForUser(long id, long userId);

    FinancialMovement updateForUser(long id, long userId, FinancialMovement movement);

    MovementPage findForUser(long userId, LocalDate from, LocalDate until, MovementType type, int page, int pageSize);

    BigDecimal totalForUser(long userId, MovementType type, LocalDate from, LocalDate until);

    BigDecimal totalForUserByPaymentMethod(long userId, MovementType type, PaymentMethod paymentMethod,
                                           LocalDate from, LocalDate until);

    BigDecimal totalExpensesByClassification(long userId, ExpenseType classification, LocalDate from, LocalDate until);

    BigDecimal totalAntExpenses(long userId, LocalDate from, LocalDate until);

    List<CategoryTotal> categoryTotals(long userId, MovementType type, LocalDate from, LocalDate until);

    long countForUser(long userId, LocalDate from, LocalDate until);

    record CategoryTotal(String categoryName, BigDecimal amount) {}

    record MovementPage(java.util.List<FinancialMovement> content, int number, int totalPages, long totalElements,
                        boolean first, boolean last, boolean empty) {}
}

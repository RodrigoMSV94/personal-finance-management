package com.personalfinancemanagement.application.fixedexpense;

import java.math.BigDecimal;
import com.personalfinancemanagement.domain.movement.ExpenseType;
import com.personalfinancemanagement.domain.movement.PaymentMethod;

public record FixedExpenseTemplate(Long id, String description, BigDecimal amount, long categoryId,
                                   ExpenseType expenseType, PaymentMethod paymentMethod, String notes) {}

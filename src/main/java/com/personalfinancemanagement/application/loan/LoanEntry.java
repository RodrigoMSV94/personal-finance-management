package com.personalfinancemanagement.application.loan;

import com.personalfinancemanagement.domain.loan.LoanDirection;

import java.math.BigDecimal;
import java.time.LocalDate;

public record LoanEntry(Long id, LoanDirection direction, String personName, String description,
                        BigDecimal amount, int installments, LocalDate loanDate, String notes, boolean settled) {
}

package com.personalfinancemanagement.presentation.movement;

import com.personalfinancemanagement.domain.movement.ExpenseType;
import com.personalfinancemanagement.domain.movement.MovementType;
import com.personalfinancemanagement.domain.movement.PaymentMethod;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;

public class CreateMovementForm {
    @NotBlank
    @Size(max = 160)
    private String description;
    @NotNull
    @DecimalMin(value = "0.01")
    @Digits(integer = 12, fraction = 2)
    private BigDecimal amount;
    @NotNull
    private LocalDate movementDate;
    @NotNull
    private Long categoryId;
    private PaymentMethod paymentMethod;
    private ExpenseType expenseType;
    private boolean antExpense;
    @Size(max = 1000)
    private String notes;

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public LocalDate getMovementDate() { return movementDate; }
    public void setMovementDate(LocalDate movementDate) { this.movementDate = movementDate; }
    public Long getCategoryId() { return categoryId; }
    public void setCategoryId(Long categoryId) { this.categoryId = categoryId; }
    public PaymentMethod getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(PaymentMethod paymentMethod) { this.paymentMethod = paymentMethod; }
    public ExpenseType getExpenseType() { return expenseType; }
    public void setExpenseType(ExpenseType expenseType) { this.expenseType = expenseType; }
    public boolean isAntExpense() { return antExpense; }
    public void setAntExpense(boolean antExpense) { this.antExpense = antExpense; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}

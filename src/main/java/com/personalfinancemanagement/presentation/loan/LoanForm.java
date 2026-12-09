package com.personalfinancemanagement.presentation.loan;

import com.personalfinancemanagement.domain.loan.LoanDirection;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public class LoanForm {
    @NotNull
    private LoanDirection direction = LoanDirection.LENT;
    @NotBlank
    @Size(max = 120)
    private String personName;
    @NotBlank
    @Size(max = 160)
    private String description;
    @NotNull
    @DecimalMin("0.01")
    @Digits(integer = 12, fraction = 2)
    private BigDecimal amount;
    @Min(1)
    private int installments = 1;
    @NotNull
    private LocalDate loanDate;
    @Size(max = 1000)
    private String notes;

    public LoanDirection getDirection() { return direction; }
    public void setDirection(LoanDirection direction) { this.direction = direction; }
    public String getPersonName() { return personName; }
    public void setPersonName(String personName) { this.personName = personName; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public int getInstallments() { return installments; }
    public void setInstallments(int installments) { this.installments = installments; }
    public LocalDate getLoanDate() { return loanDate; }
    public void setLoanDate(LocalDate loanDate) { this.loanDate = loanDate; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}

package com.personalfinancemanagement.presentation.futurepurchase;

import com.personalfinancemanagement.application.futurepurchase.FuturePurchase;
import com.personalfinancemanagement.application.futurepurchase.FuturePurchasePriority;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public class FuturePurchaseForm {
    @NotBlank
    @Size(max = 120)
    private String name;

    @NotNull
    @DecimalMin("0")
    @Digits(integer = 12, fraction = 2)
    private BigDecimal estimatedPrice = BigDecimal.ZERO;

    @NotNull
    private FuturePurchasePriority priority = FuturePurchasePriority.MEDIUM;

    @Size(max = 1000)
    private String notes;

    public FuturePurchase toPurchase() {
        return new FuturePurchase(null, name, estimatedPrice, priority, notes, false, null);
    }

    public FuturePurchase toPurchase(long id) {
        return new FuturePurchase(id, name, estimatedPrice, priority, notes, false, null);
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public BigDecimal getEstimatedPrice() { return estimatedPrice; }
    public void setEstimatedPrice(BigDecimal estimatedPrice) { this.estimatedPrice = estimatedPrice; }
    public FuturePurchasePriority getPriority() { return priority; }
    public void setPriority(FuturePurchasePriority priority) { this.priority = priority; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}

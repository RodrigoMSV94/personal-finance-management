package com.personalfinancemanagement.presentation.shopping;

import com.personalfinancemanagement.application.shopping.ShoppingListItem;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public class ShoppingListItemForm {
    private Long id;
    @NotBlank
    @Size(max = 120)
    private String name;
    @NotNull
    @DecimalMin("0")
    @Digits(integer = 9, fraction = 3)
    private BigDecimal quantity = BigDecimal.ONE;
    @DecimalMin("0")
    @Digits(integer = 12, fraction = 2)
    private BigDecimal unitPrice;
    @Size(max = 120)
    private String storeName;
    @Size(max = 500)
    private String notes;
    private boolean purchased;

    public ShoppingListItem toItem() {
        return new ShoppingListItem(id, name, quantity, unitPrice, storeName, notes, purchased, null);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public BigDecimal getQuantity() { return quantity; }
    public void setQuantity(BigDecimal quantity) { this.quantity = quantity; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public void setUnitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice; }
    public String getStoreName() { return storeName; }
    public void setStoreName(String storeName) { this.storeName = storeName; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public boolean isPurchased() { return purchased; }
    public void setPurchased(boolean purchased) { this.purchased = purchased; }
}

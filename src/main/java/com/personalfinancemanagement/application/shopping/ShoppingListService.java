package com.personalfinancemanagement.application.shopping;

import com.personalfinancemanagement.application.port.ShoppingListPort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

@Service
public class ShoppingListService {
    private final ShoppingListPort shoppingListPort;

    public ShoppingListService(ShoppingListPort shoppingListPort) {
        this.shoppingListPort = shoppingListPort;
    }

    @Transactional
    public List<ShoppingListItem> items(long userId, YearMonth month) {
        long listId = shoppingListPort.getOrCreate(userId, month);
        return shoppingListPort.itemsForUser(userId, listId);
    }

    @Transactional
    public ShoppingListItem save(long userId, YearMonth month, ShoppingListItem item) {
        long listId = shoppingListPort.getOrCreate(userId, month);
        return shoppingListPort.saveItem(userId, listId, item);
    }

    @Transactional
    public List<ShoppingListItem> saveAll(long userId, YearMonth month, List<ShoppingListItem> items) {
        long listId = shoppingListPort.getOrCreate(userId, month);
        return shoppingListPort.saveItems(userId, listId, items);
    }

    @Transactional
    public boolean delete(long userId, long itemId) {
        return shoppingListPort.deleteItem(userId, itemId);
    }

    @Transactional
    public int registerPurchased(long userId, YearMonth month, long categoryId) {
        long listId = shoppingListPort.getOrCreate(userId, month);
        return shoppingListPort.registerPurchasedItems(userId, listId, categoryId, month.atEndOfMonth());
    }

    @Transactional(readOnly = true)
    public boolean includesPurchasedAsVariable(long userId, YearMonth month) {
        long listId = shoppingListPort.getOrCreate(userId, month);
        return shoppingListPort.includesPurchasedAsVariable(userId, listId);
    }

    @Transactional
    public boolean setIncludePurchasedAsVariable(long userId, YearMonth month, long categoryId, boolean include) {
        long listId = shoppingListPort.getOrCreate(userId, month);
        return shoppingListPort.setIncludePurchasedAsVariable(userId, listId, categoryId, include,
                month.atEndOfMonth());
    }
}

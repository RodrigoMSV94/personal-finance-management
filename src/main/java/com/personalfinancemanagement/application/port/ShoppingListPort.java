package com.personalfinancemanagement.application.port;

import com.personalfinancemanagement.application.shopping.ShoppingListItem;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

public interface ShoppingListPort {
    long getOrCreate(long userId, YearMonth month);

    List<ShoppingListItem> itemsForUser(long userId, long listId);

    ShoppingListItem saveItem(long userId, long listId, ShoppingListItem item);

    List<ShoppingListItem> saveItems(long userId, long listId, List<ShoppingListItem> items);

    boolean deleteItem(long userId, long itemId);

    int registerPurchasedItems(long userId, long listId, long categoryId, LocalDate date);

    boolean includesPurchasedAsVariable(long userId, long listId);

    boolean setIncludePurchasedAsVariable(long userId, long listId, long categoryId, boolean include, LocalDate date);
}

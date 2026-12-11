package com.personalfinancemanagement.application.port;

import com.personalfinancemanagement.application.futurepurchase.FuturePurchase;

import java.util.List;
import java.util.Optional;

public interface FuturePurchasePort {
    List<FuturePurchase> findActiveForUser(long userId);

    Optional<FuturePurchase> findForUser(long userId, long id);

    FuturePurchase save(long userId, FuturePurchase purchase);

    boolean markAddedToCanvas(long userId, long id);

    boolean deactivate(long userId, long id);
}

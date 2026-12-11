package com.personalfinancemanagement.application.port;

import com.personalfinancemanagement.application.loan.LoanEntry;

import java.util.List;

public interface LoanPort {
    List<LoanEntry> loansForUser(long userId);

    LoanEntry save(long userId, LoanEntry loan);
}

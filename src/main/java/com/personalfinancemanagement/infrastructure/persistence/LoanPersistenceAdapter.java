package com.personalfinancemanagement.infrastructure.persistence;

import com.personalfinancemanagement.application.loan.LoanEntry;
import com.personalfinancemanagement.application.port.LoanPort;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
class LoanPersistenceAdapter implements LoanPort {
    private final LoanJpaRepository loans;
    private final UserJpaRepository users;

    LoanPersistenceAdapter(LoanJpaRepository loans, UserJpaRepository users) {
        this.loans = loans;
        this.users = users;
    }

    @Override
    @Transactional(readOnly = true)
    public List<LoanEntry> loansForUser(long userId) {
        return loans.findByUserIdOrderByLoanDateDescIdDesc(userId).stream().map(this::toEntry).toList();
    }

    @Override
    @Transactional
    public LoanEntry save(long userId, LoanEntry value) {
        LoanJpaEntity entity;
        if (value.id() == null) {
            entity = new LoanJpaEntity();
            entity.setUser(users.getReferenceById(userId));
        } else {
            entity = loans.findByIdAndUserId(value.id(), userId)
                    .orElseThrow(() -> new IllegalArgumentException("No se encontró el préstamo."));
        }
        entity.setDirection(value.direction());
        entity.setPersonName(value.personName());
        entity.setDescription(value.description());
        entity.setAmount(value.amount());
        entity.setInstallments(value.installments());
        entity.setLoanDate(value.loanDate());
        entity.setNotes(value.notes());
        entity.setSettled(value.settled());
        return toEntry(loans.save(entity));
    }

    private LoanEntry toEntry(LoanJpaEntity entity) {
        return new LoanEntry(entity.getId(), entity.getDirection(), entity.getPersonName(), entity.getDescription(),
                entity.getAmount(), entity.getInstallments(), entity.getLoanDate(), entity.getNotes(), entity.isSettled());
    }
}

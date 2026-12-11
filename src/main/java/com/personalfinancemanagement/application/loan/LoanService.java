package com.personalfinancemanagement.application.loan;

import com.personalfinancemanagement.application.port.LoanPort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class LoanService {
    private final LoanPort loanPort;

    public LoanService(LoanPort loanPort) {
        this.loanPort = loanPort;
    }

    @Transactional(readOnly = true)
    public List<LoanEntry> loansForUser(long userId) {
        return loanPort.loansForUser(userId);
    }

    @Transactional
    public LoanEntry save(long userId, LoanEntry loan) {
        if (loan.direction() == null) {
            throw new IllegalArgumentException("Selecciona si prestaste o te prestaron el dinero.");
        }
        if (loan.personName() == null || loan.personName().isBlank() || loan.personName().trim().length() > 120) {
            throw new IllegalArgumentException("La persona debe tener entre 1 y 120 caracteres.");
        }
        if (loan.description() == null || loan.description().isBlank() || loan.description().trim().length() > 160) {
            throw new IllegalArgumentException("La descripción debe tener entre 1 y 160 caracteres.");
        }
        if (loan.amount() == null || loan.amount().signum() <= 0) {
            throw new IllegalArgumentException("El monto debe ser mayor que 0.");
        }
        if (loan.installments() <= 0) {
            throw new IllegalArgumentException("El número de cuotas debe ser mayor que 0.");
        }
        if (loan.loanDate() == null) {
            throw new IllegalArgumentException("Indica la fecha del préstamo.");
        }
        if (loan.notes() != null && loan.notes().length() > 1000) {
            throw new IllegalArgumentException("Las notas no pueden superar 1000 caracteres.");
        }
        return loanPort.save(userId, new LoanEntry(loan.id(), loan.direction(), loan.personName().trim(),
                loan.description().trim(), loan.amount(), loan.installments(), loan.loanDate(),
                loan.notes() == null || loan.notes().isBlank() ? null : loan.notes().trim(), loan.settled()));
    }
}

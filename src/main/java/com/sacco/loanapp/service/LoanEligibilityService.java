
package com.sacco.loanapp.service;

import com.sacco.loanapp.model.Loan;
import com.sacco.loanapp.model.Loan.LoanStatus;
import com.sacco.loanapp.model.User;
import com.sacco.loanapp.repository.LoanRepository;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class LoanEligibilityService {

    private final LoanRepository loanRepository;

    public LoanEligibilityService(LoanRepository loanRepository) {
        this.loanRepository = loanRepository;
    }

    public boolean isEligible(User member) {

        List<Loan> approvedLoans =
            loanRepository.findByMemberAndStatus(member, LoanStatus.APPROVED);

        LocalDate today = LocalDate.now();

        boolean hasBlockingLoan = approvedLoans.stream()
            .anyMatch(loan ->
                loan.getDueDate() != null &&
                !loan.getDueDate().isBefore(today) // active
                || loan.getDueDate().isBefore(today) // overdue
            );

        return !hasBlockingLoan && member.isEnabled();
    }
}



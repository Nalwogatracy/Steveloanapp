
package com.sacco.loanapp.service;


import com.sacco.loanapp.model.Loan;
import com.sacco.loanapp.model.Loan.LoanStatus;
import com.sacco.loanapp.model.User;
import com.sacco.loanapp.repository.LoanRepository;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Optional;

@Service
public class LoanService {

    private final LoanRepository loanRepository;

    public LoanService(LoanRepository loanRepository) {
        this.loanRepository = loanRepository;
    }

    public Loan saveLoan(Loan loan) {
        return loanRepository.save(loan);
    }

    public List<Loan> findByMember(User member) {
        return loanRepository.findByMember(member);
    }

    public List<Loan> findByStatus(LoanStatus status) {
        return loanRepository.findByStatus(status);
    }

    public Optional<Loan> findById(Long id) {
        return loanRepository.findById(id);
    }
}

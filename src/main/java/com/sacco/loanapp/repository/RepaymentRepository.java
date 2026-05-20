package com.sacco.loanapp.repository;

import com.sacco.loanapp.model.Loan;
import com.sacco.loanapp.model.Repayment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface RepaymentRepository extends JpaRepository<Repayment, Long> {
    List<Repayment> findByLoan(Loan loan);
}


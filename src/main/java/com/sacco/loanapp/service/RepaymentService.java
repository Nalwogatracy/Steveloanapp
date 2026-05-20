
package com.sacco.loanapp.service;

import com.sacco.loanapp.model.Loan;
import com.sacco.loanapp.model.Repayment;
import com.sacco.loanapp.repository.RepaymentRepository;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class RepaymentService {

    private final RepaymentRepository repaymentRepository;

    public RepaymentService(RepaymentRepository repaymentRepository) {
        this.repaymentRepository = repaymentRepository;
    }

    public Repayment saveRepayment(Repayment repayment) {
        return repaymentRepository.save(repayment);
    }

    public List<Repayment> findByLoan(Loan loan) {
        return repaymentRepository.findByLoan(loan);
    }
}

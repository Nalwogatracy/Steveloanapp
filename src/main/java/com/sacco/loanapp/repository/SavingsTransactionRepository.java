package com.sacco.loanapp.repository;

import com.sacco.loanapp.model.SavingsAccount;
import com.sacco.loanapp.model.SavingsTransaction;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SavingsTransactionRepository extends JpaRepository<SavingsTransaction, Long> {
    List<SavingsTransaction> findBySavingsAccountOrderByTransactionDateDesc(SavingsAccount account);
    List<SavingsTransaction> findTop10BySavingsAccountOrderByTransactionDateDesc(SavingsAccount account);
}

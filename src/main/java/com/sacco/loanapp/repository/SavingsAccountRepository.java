package com.sacco.loanapp.repository;

import com.sacco.loanapp.model.SavingsAccount;
import com.sacco.loanapp.model.User;
import java.math.BigDecimal;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface SavingsAccountRepository extends JpaRepository<SavingsAccount, Long> {
    Optional<SavingsAccount> findByMember(User member);
    Optional<SavingsAccount> findByAccountNumber(String accountNumber);
    boolean existsByMember(User member);
    long countByStatus(String status);

    @Query("SELECT COALESCE(SUM(s.balance), 0) FROM SavingsAccount s WHERE s.status = 'ACTIVE'")
    BigDecimal getTotalSavingsBalance();
}

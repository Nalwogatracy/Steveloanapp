package com.sacco.loanapp.service;

import com.sacco.loanapp.model.SavingsAccount;
import com.sacco.loanapp.model.SavingsTransaction;
import com.sacco.loanapp.model.SavingsTransaction.TransactionType;
import com.sacco.loanapp.model.User;
import com.sacco.loanapp.repository.SavingsAccountRepository;
import com.sacco.loanapp.repository.SavingsTransactionRepository;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SavingsService {

    private final SavingsAccountRepository accountRepo;
    private final SavingsTransactionRepository txRepo;

    public SavingsService(SavingsAccountRepository accountRepo,
                          SavingsTransactionRepository txRepo) {
        this.accountRepo = accountRepo;
        this.txRepo = txRepo;
    }

    @Transactional
    public SavingsAccount openAccount(User member) {
        if (accountRepo.existsByMember(member)) {
            throw new RuntimeException("Member already has a savings account");
        }
        SavingsAccount account = new SavingsAccount();
        account.setMember(member);
        account.setAccountNumber("SAV-" + System.currentTimeMillis());
        account.setBalance(BigDecimal.ZERO);
        account.setStatus("ACTIVE");
        return accountRepo.save(account);
    }

    @Transactional
    public SavingsTransaction deposit(SavingsAccount account, BigDecimal amount, String description) {
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new RuntimeException("Deposit amount must be positive");
        }
        if (!"ACTIVE".equals(account.getStatus())) {
            throw new RuntimeException("Savings account is not active");
        }
        BigDecimal balanceBefore = account.getBalance();
        BigDecimal balanceAfter = balanceBefore.add(amount);
        account.setBalance(balanceAfter);
        accountRepo.save(account);

        SavingsTransaction tx = new SavingsTransaction();
        tx.setSavingsAccount(account);
        tx.setType(TransactionType.DEPOSIT);
        tx.setAmount(amount);
        tx.setBalanceBefore(balanceBefore);
        tx.setBalanceAfter(balanceAfter);
        tx.setDescription(description != null ? description : "Deposit");
        tx.setTransactionDate(LocalDateTime.now());
        return txRepo.save(tx);
    }

    @Transactional
    public SavingsTransaction withdraw(SavingsAccount account, BigDecimal amount, String description) {
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new RuntimeException("Withdrawal amount must be positive");
        }
        if (!"ACTIVE".equals(account.getStatus())) {
            throw new RuntimeException("Savings account is not active");
        }
        if (account.getBalance().compareTo(amount) < 0) {
            throw new RuntimeException("Insufficient savings balance");
        }
        BigDecimal balanceBefore = account.getBalance();
        BigDecimal balanceAfter = balanceBefore.subtract(amount);
        account.setBalance(balanceAfter);
        accountRepo.save(account);

        SavingsTransaction tx = new SavingsTransaction();
        tx.setSavingsAccount(account);
        tx.setType(TransactionType.WITHDRAWAL);
        tx.setAmount(amount);
        tx.setBalanceBefore(balanceBefore);
        tx.setBalanceAfter(balanceAfter);
        tx.setDescription(description != null ? description : "Withdrawal");
        tx.setTransactionDate(LocalDateTime.now());
        return txRepo.save(tx);
    }

    public Optional<SavingsAccount> findByMember(User member) {
        return accountRepo.findByMember(member);
    }

    public List<SavingsTransaction> getRecentTransactions(SavingsAccount account) {
        return txRepo.findTop10BySavingsAccountOrderByTransactionDateDesc(account);
    }

    public List<SavingsTransaction> getAllTransactions(SavingsAccount account) {
        return txRepo.findBySavingsAccountOrderByTransactionDateDesc(account);
    }

    public BigDecimal getTotalSavingsBalance() {
        return accountRepo.getTotalSavingsBalance();
    }

    public long countActiveAccounts() {
        return accountRepo.countByStatus("ACTIVE");
    }
}

package com.sacco.loanapp.repository;

import com.sacco.loanapp.model.Loan;
import com.sacco.loanapp.model.Loan.LoanStatus;
import com.sacco.loanapp.model.User;
import java.time.LocalDate;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface LoanRepository extends JpaRepository<Loan, Long> {
    List<Loan> findByMember(User member);
    boolean existsByMemberAndStatus(User member, LoanStatus status);
    List<Loan> findByStatus(LoanStatus status);
    List<Loan> findByMemberAndStatus(User member, LoanStatus status);
    List<Loan> findByStatusAndDueDate(LoanStatus status, LocalDate dueDate);
    List<Loan> findByMemberId(Long memberId);
    List<Loan> findByStatusAndDueDateBefore(LoanStatus status, LocalDate date);
    List<Loan> findTop5ByMemberOrderByStartDateDesc(User member);
    long countByMember(User member);
    Optional<Loan> findTopByMemberIdOrderByIdDesc(Long memberId);
    List<Loan> findByMemberOrderByStartDateDesc(User member);
    
    
    //List<Loan> findByUser(User user);

}

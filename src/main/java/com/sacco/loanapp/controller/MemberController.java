package com.sacco.loanapp.controller;

import com.sacco.loanapp.model.Loan;
import com.sacco.loanapp.model.SavingsAccount;
import com.sacco.loanapp.model.User;
import com.sacco.loanapp.repository.LoanRepository;
import com.sacco.loanapp.repository.UserRepository;
import com.sacco.loanapp.service.SavingsService;
import java.math.BigDecimal;
import java.security.Principal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class MemberController {

    private final UserRepository userRepository;
    private final LoanRepository loanRepository;
    private final SavingsService savingsService;

    public MemberController(UserRepository userRepository,
                            LoanRepository loanRepository,
                            SavingsService savingsService) {
        this.userRepository = userRepository;
        this.loanRepository = loanRepository;
        this.savingsService = savingsService;
    }

    @GetMapping("/member/dashboard")
    public String memberDashboard(Principal principal, Model model) {

        User user = userRepository.findByEmail(principal.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));

        List<Loan> loans = loanRepository.findByMember(user);

        // ── Total outstanding balance (active + overdue loans only) ──────────
        BigDecimal totalBalance = loans.stream()
                .filter(l -> "active".equals(l.getUiStatus())
                          || "overdue".equals(l.getUiStatus()))
                .map(Loan::getOutstandingBalance)
                .filter(b -> b != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // ── Loans whose due date falls in the current month ──────────────────
        LocalDate today = LocalDate.now();
        long dueThisMonth = loans.stream()
                .filter(l -> l.getDueDate() != null
                        && l.getDueDate().getMonth() == today.getMonth()
                        && l.getDueDate().getYear()  == today.getYear()
                        && !"completed".equals(l.getUiStatus())
                        && !"rejected".equals(l.getUiStatus()))
                .count();

        // ── Completed / fully paid loans ─────────────────────────────────────
        List<Loan> paidLoans = loans.stream()
                .filter(l -> "completed".equals(l.getUiStatus()))
                .collect(Collectors.toList());

        Optional<SavingsAccount> savingsOpt = savingsService.findByMember(user);
        model.addAttribute("savingsAccount", savingsOpt.orElse(null));
        model.addAttribute("savingsTransactions",
            savingsOpt.map(a -> savingsService.getRecentTransactions(a)).orElse(List.of()));

        model.addAttribute("user",         user);
        model.addAttribute("loans",        loans);
        model.addAttribute("totalBalance", String.format("%,.2f", totalBalance));
        model.addAttribute("dueThisMonth", dueThisMonth);
        model.addAttribute("paidLoans",    paidLoans);

        return "member_dashboard";
    }
}
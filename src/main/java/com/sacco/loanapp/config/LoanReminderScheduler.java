package com.sacco.loanapp.config;

import com.sacco.loanapp.model.Loan;
import com.sacco.loanapp.model.Loan.LoanStatus;
import com.sacco.loanapp.repository.LoanRepository;
import com.sacco.loanapp.service.NotificationService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class LoanReminderScheduler {

    private final LoanRepository loanRepository;
    private final NotificationService notificationService;

    public LoanReminderScheduler(
            LoanRepository loanRepository,
            NotificationService notificationService) {
        this.loanRepository = loanRepository;
        this.notificationService = notificationService;
    }

    @Scheduled(cron = "0 0 8 * * *")
    public void processLoanReminders() {

        LocalDate today = LocalDate.now();

        List<Loan> approvedLoans =
            loanRepository.findByStatus(LoanStatus.APPROVED);

        for (Loan loan : approvedLoans) {

            if (loan.getDueDate() == null) continue;

            long daysRemaining =
                ChronoUnit.DAYS.between(today, loan.getDueDate());

            // Final due date reminders
            if (daysRemaining == 14 || daysRemaining == 7 || daysRemaining == 3) {
                notificationService.sendReminder(loan, daysRemaining);
            }

            if (daysRemaining == 0) {
                notificationService.sendDueToday(loan);
            }

            if (daysRemaining < 0) {
                notificationService.sendOverdue(loan);
            }

            // Check for missed monthly installments
            checkMissedInstallments(loan, today);
        }
    }

    private void checkMissedInstallments(Loan loan, LocalDate today) {
        if (loan.getFirstRepaymentDate() == null
            || loan.getMonthlyInstallment() == null
            || loan.getMonthlyInstallment().compareTo(BigDecimal.ZERO) == 0) {
            return;
        }

        // Only check if first repayment date has passed
        if (today.isBefore(loan.getFirstRepaymentDate())) return;

        // How many installments should have been paid by now
        long monthsSinceFirstPayment =
            ChronoUnit.MONTHS.between(loan.getFirstRepaymentDate(), today);

        if (monthsSinceFirstPayment <= 0) return;

        // How many installments actually paid
        BigDecimal paidAmount = loan.getTotalPaid();
        long installmentsPaid =
            paidAmount.divide(loan.getMonthlyInstallment(), RoundingMode.DOWN).longValue();

        long missedMonths = monthsSinceFirstPayment - installmentsPaid;

        if (missedMonths > 0) {
            BigDecimal expectedAmount =
                loan.getMonthlyInstallment().multiply(BigDecimal.valueOf(missedMonths));
            notificationService.sendMissedInstallment(loan, (int) missedMonths, expectedAmount);
        }
    }
}

package com.sacco.loanapp.service;

import com.sacco.loanapp.model.Loan;
import com.sacco.loanapp.model.User;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class NotificationService {

    private final JavaMailSender mailSender;
    private final SimpMessagingTemplate messagingTemplate;

    public NotificationService(JavaMailSender mailSender,
                               SimpMessagingTemplate messagingTemplate) {
        this.mailSender = mailSender;
        this.messagingTemplate = messagingTemplate;
    }

    public void sendReminder(Loan loan, long daysRemaining) {
        String subject = "Loan Repayment Reminder";
        String message = String.format("""
            Dear %s,

            This is a reminder that your loan (LN-%d) of USh %, .2f is due in %d days.

            Outstanding Balance: USh %, .2f
            Monthly Installment: USh %, .2f
            Due Date: %s

            Please ensure you make your payment on time to avoid penalties.

            Thank you,
            Steve SACCO & Loan Services
            """,
            loan.getMember().getFullName(),
            loan.getId(),
            loan.getAmount(),
            daysRemaining,
            loan.getOutstandingBalance(),
            loan.getMonthlyInstallment() != null ? loan.getMonthlyInstallment() : BigDecimal.ZERO,
            loan.getDueDate() != null ? loan.getDueDate().toString() : "N/A"
        );
        String shortMsg = String.format("Reminder: Your loan LN-%d of USh %, .2f is due in %d days.",
            loan.getId(), loan.getAmount(), daysRemaining);
        notifyUser(loan, subject, message, shortMsg);
    }

    public void sendDueToday(Loan loan) {
        String subject = "Loan Payment Due Today";
        String message = String.format("""
            Dear %s,

            Your loan (LN-%d) payment is DUE TODAY!

            Outstanding Balance: USh %, .2f
            Amount Due: USh %, .2f

            Please make your payment immediately to avoid late fees.

            Thank you,
            Steve SACCO & Loan Services
            """,
            loan.getMember().getFullName(),
            loan.getId(),
            loan.getOutstandingBalance(),
            loan.getMonthlyInstallment() != null ? loan.getMonthlyInstallment() : loan.getOutstandingBalance()
        );
        notifyUser(loan, subject, message, "Your loan payment is DUE TODAY. Please pay immediately.");
    }

    public void sendOverdue(Loan loan) {
        String subject = "URGENT: Loan Overdue";
        String message = String.format("""
            Dear %s,

            Your loan (LN-%d) is now OVERDUE!

            Outstanding Balance: USh %, .2f
            Original Due Date: %s
            Days Overdue: %d

            Please make your payment IMMEDIATELY to avoid further penalties and
            potential impact on your credit rating.

            Thank you,
            Steve SACCO & Loan Services
            """,
            loan.getMember().getFullName(),
            loan.getId(),
            loan.getOutstandingBalance(),
            loan.getDueDate() != null ? loan.getDueDate().toString() : "N/A",
            loan.getDueDate() != null ?
                java.time.temporal.ChronoUnit.DAYS.between(loan.getDueDate(), java.time.LocalDate.now()) : 0
        );
        notifyUser(loan, subject, message, "URGENT: Your loan is OVERDUE. Please pay immediately.");
    }

    public void sendMissedInstallment(Loan loan, int missedMonths, BigDecimal expectedAmount) {
        String subject = "Missed Loan Installment Notice";
        String message = String.format("""
            Dear %s,

            You have missed %d installment payment(s) on your loan (LN-%d).

            Missed Amount: USh %, .2f
            Outstanding Balance: USh %, .2f

            Please make your payment as soon as possible to avoid penalties.

            Thank you,
            Steve SACCO & Loan Services
            """,
            loan.getMember().getFullName(),
            missedMonths,
            loan.getId(),
            expectedAmount,
            loan.getOutstandingBalance()
        );
        String shortMsg = String.format("Reminder: You have %d missed installment(s) on loan LN-%d.",
            missedMonths, loan.getId());
        notifyUser(loan, subject, message, shortMsg);
    }

    public void notifyUser(Loan loan, String subject, String htmlMessage, String shortMessage) {
        User user = loan.getMember();
        sendEmail(user.getEmail(), subject, htmlMessage);
        messagingTemplate.convertAndSend(
                "/topic/notifications/" + user.getId(),
                shortMessage
        );
    }

    public void notifyUser(Loan loan, String message) {
        User user = loan.getMember();
        sendEmail(user.getEmail(), "Loan Notification", message);
        messagingTemplate.convertAndSend(
                "/topic/notifications/" + user.getId(),
                message
        );
    }

    public void notifyUser(User user, String message) {
        sendEmail(user.getEmail(), "Message from SACCO Admin", message);
        messagingTemplate.convertAndSend(
                "/topic/notifications/" + user.getId(),
                message
        );
    }

    private void sendEmail(String to, String subject, String text) {
        try {
            SimpleMailMessage email = new SimpleMailMessage();
            email.setTo(to);
            email.setSubject(subject);
            email.setText(text);
            mailSender.send(email);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void sendEmailWithAttachments(String to, String subject, String text, MultipartFile[] attachments) throws MessagingException, IOException {
        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, true);
        helper.setTo(to);
        helper.setSubject(subject);
        helper.setText(text);
        if (attachments != null) {
            for (MultipartFile file : attachments) {
                helper.addAttachment(file.getOriginalFilename(), new ByteArrayResource(file.getBytes()));
            }
        }
        mailSender.send(message);
    }
}

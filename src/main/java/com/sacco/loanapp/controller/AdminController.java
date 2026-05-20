package com.sacco.loanapp.controller;

import com.sacco.loanapp.config.LoanRates;
import static com.sacco.loanapp.config.LoanRates.INSURANCE_FEE_RATE;
import static com.sacco.loanapp.config.LoanRates.INTEREST_RATE;
import static com.sacco.loanapp.config.LoanRates.PROCESSING_FEE_RATE;
import com.sacco.loanapp.model.Loan;
import com.sacco.loanapp.model.Loan.LoanStatus;
import com.sacco.loanapp.model.Role;
import com.sacco.loanapp.model.User;
import com.sacco.loanapp.repository.LoanRepository;
import com.sacco.loanapp.repository.RoleRepository;
import com.sacco.loanapp.repository.UserRepository;
import com.sacco.loanapp.service.NotificationService;
import com.sacco.loanapp.service.SavingsService;
import com.sacco.loanapp.service.SmsService;
import java.io.InputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.sf.jasperreports.engine.JasperCompileManager;
import net.sf.jasperreports.engine.JasperExportManager;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.JasperReport;
import net.sf.jasperreports.engine.data.JRBeanCollectionDataSource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class AdminController {

    private final UserRepository userRepository;
    private final LoanRepository loanRepository;
    private final RoleRepository roleRepo;
    private final PasswordEncoder passwordEncoder;
    private final NotificationService notificationService;
    private final SmsService smsService;
    private final SavingsService savingsService;

    public AdminController(UserRepository userRepository,
                           RoleRepository roleRepo,
                           LoanRepository loanRepository,
                           NotificationService notificationService,
                           SmsService smsService,
                           PasswordEncoder passwordEncoder,
                           SavingsService savingsService) {
        this.userRepository = userRepository;
        this.roleRepo = roleRepo;
        this.loanRepository = loanRepository;
        this.passwordEncoder = passwordEncoder;
        this.notificationService = notificationService;
        this.smsService = smsService;
        this.savingsService = savingsService;
    }

    @GetMapping("/admin/dashboard")
    public String adminDashboard(Model model) {

        // All users
        List<User> users = userRepository.findAll();
        model.addAttribute("users", users);

        // Only members
        List<User> members = userRepository.findAll().stream()
                .filter(u -> u.getRoles().stream()
                        .anyMatch(r -> r.getName().equals("MEMBER")))
                .toList();
        model.addAttribute("members", members);
        model.addAttribute("loans", loanRepository.findAll());

        // Loans by status
        model.addAttribute("pendingLoans", loanRepository.findByStatus(LoanStatus.PENDING));
        model.addAttribute("approvedLoans", loanRepository.findByStatus(LoanStatus.APPROVED));
        model.addAttribute("rejectedLoans", loanRepository.findByStatus(LoanStatus.REJECTED));

        model.addAttribute("totalSavings", savingsService.getTotalSavingsBalance());
        model.addAttribute("activeSavingsAccounts", savingsService.countActiveAccounts());

        return "admin_dashboard";
    }
    
    @PostMapping("/admin/add-user")
    public String addUser(@RequestParam String fullName,
                          @RequestParam String email,
                          @RequestParam String password,
                          @RequestParam String role,
                          @RequestParam(required = false) String phoneNumber,
                          @RequestParam(required = false) String idNumber,
                          @RequestParam(required = false) String address,
                          @RequestParam(required = false) String employement,
                          @RequestParam(required = false) BigDecimal monthlyIncome) {
        User newUser = new User();
        newUser.setFullName(fullName);
        newUser.setEmail(email);
        newUser.setPassword(passwordEncoder.encode(password));
        newUser.setEnabled(true);
        newUser.setPhoneNumber(phoneNumber);
        newUser.setIdNumber(idNumber);
        newUser.setAddress(address);
        newUser.setEmployement(employement);
        newUser.setMonthlyIncome(monthlyIncome);
        newUser.setJoinDate(LocalDate.now());

        Role userRole = roleRepo.findByName(role).orElseThrow(() ->
                new RuntimeException("Role not found: " + role));
        newUser.setRoles(Set.of(userRole));

        userRepository.save(newUser);

        return "redirect:/admin/dashboard";
    }
    
    @PostMapping("/admin/approve-loan/{id}")
    public String approveLoan(@PathVariable Long id) {
        Loan loan = loanRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Loan not found"));
            if (loan.getStatus() != Loan.LoanStatus.PENDING) {
            throw new RuntimeException("Only pending loans can be approved");
        }
            BigDecimal principal = loan.getAmount();
        BigDecimal interestRate, processingRate, insuranceRate;

        switch(loan.getLoanType().toUpperCase()) {
            case "PERSONAL":
                interestRate = new BigDecimal("12");
                processingRate = new BigDecimal("2");
                insuranceRate = new BigDecimal("1");
                break;
            case "BUSINESS":
                interestRate = new BigDecimal("10");
                processingRate = new BigDecimal("2");
                insuranceRate = new BigDecimal("1");
                break;
            case "EMERGENCY":
                interestRate = new BigDecimal("15");
                processingRate = new BigDecimal("2.5");
                insuranceRate = new BigDecimal("1.5");
                break;
            case "EDUCATION":
                interestRate = new BigDecimal("8");
                processingRate = new BigDecimal("1");
                insuranceRate = new BigDecimal("1");
                break;
            default:
                interestRate = INTEREST_RATE;
                processingRate = PROCESSING_FEE_RATE;
                insuranceRate = INSURANCE_FEE_RATE;
        }

        BigDecimal interest = principal.multiply(interestRate).divide(BigDecimal.valueOf(100));
        BigDecimal processingFee = principal.multiply(processingRate).divide(BigDecimal.valueOf(100));
        BigDecimal insuranceFee = principal.multiply(insuranceRate).divide(BigDecimal.valueOf(100));

        BigDecimal totalRepayment = principal.add(interest).add(processingFee).add(insuranceFee);


        loan.setStatus(LoanStatus.APPROVED);
        loan.setOutstandingBalance(loan.getAmount());
        loan.setOutstandingBalance(totalRepayment);
        loan.setStartDate(LocalDate.now());
        loan.setDueDate(LocalDate.now().plusMonths(6));
        loanRepository.save(loan);
        String msg = "Your loan " + loan.getId() + " has been APPROVED!";
        notificationService.notifyUser(loan, msg);
        smsService.sendSms(loan.getMember().getPhoneNumber(), msg);

        return "redirect:/admin/dashboard";
    }


    @PostMapping("/admin/reject-loan/{id}")
    public String rejectLoan(@PathVariable Long id) {
        Loan loan = loanRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Loan not found"));

        loan.setStatus(LoanStatus.REJECTED);
        loanRepository.save(loan);
        String msg = "Your loan " + loan.getId() + " has been REJECTED!";
        notificationService.notifyUser(loan, msg);


        // 2️⃣ SMS notification
        smsService.sendSms(loan.getMember().getPhoneNumber(), msg);

        return "redirect:/admin/dashboard";
    }

    

@PostMapping("/admin/add-loan")
public String addLoan(@RequestParam Long memberId,
                      @RequestParam Double amount,
                      @RequestParam String loanType,
                      @RequestParam Integer repaymentPeriod, // now sent from form
                      @RequestParam(required = false) String purpose,
                      @RequestParam(required = false) String collateral,
                      @RequestParam(required = false) String guarantorName,
                      @RequestParam(required = false) String guarantorPhone,
                      @RequestParam(required = false) String guarantorId,
                      @RequestParam(required = false) String guarantorRelationship) {

    User member = userRepository.findById(memberId)
            .orElseThrow(() -> new RuntimeException("Member not found"));

    BigDecimal principal = BigDecimal.valueOf(amount);

    // Determine rates dynamically based on loan type
    BigDecimal interestRate, processingRate, insuranceRate;
    switch(loanType.toUpperCase()) {
        case "PERSONAL":
            interestRate = new BigDecimal("12");
            processingRate = new BigDecimal("2");
            insuranceRate = new BigDecimal("1");
            break;
        case "BUSINESS":
            interestRate = new BigDecimal("10");
            processingRate = new BigDecimal("2");
            insuranceRate = new BigDecimal("1");
            break;
        case "EMERGENCY":
            interestRate = new BigDecimal("15");
            processingRate = new BigDecimal("2.5");
            insuranceRate = new BigDecimal("1.5");
            break;
        case "EDUCATION":
            interestRate = new BigDecimal("8");
            processingRate = new BigDecimal("1");
            insuranceRate = new BigDecimal("1");
            break;
        default:
            interestRate = INTEREST_RATE;
            processingRate = PROCESSING_FEE_RATE;
            insuranceRate = INSURANCE_FEE_RATE;
    }

    // Calculate fees
    BigDecimal interest = principal.multiply(interestRate).divide(BigDecimal.valueOf(100));
    BigDecimal processingFee = principal.multiply(processingRate).divide(BigDecimal.valueOf(100));
    BigDecimal insuranceFee = principal.multiply(insuranceRate).divide(BigDecimal.valueOf(100));

    BigDecimal totalRepayment = principal.add(interest).add(processingFee).add(insuranceFee);

    // Set dates
    LocalDate disbursementDate = LocalDate.now();
    LocalDate firstRepaymentDate = disbursementDate.plusMonths(1);
    LocalDate dueDateCalculated = disbursementDate.plusMonths(repaymentPeriod);

    Loan loan = new Loan();
    loan.setMember(member);
    loan.setAmount(principal);
    loan.setOutstandingBalance(totalRepayment);
    loan.setTotalRepayment(totalRepayment);
    loan.setLoanType(loanType.toUpperCase());
    loan.setPurpose(purpose);
    loan.setCollateral(collateral);
    loan.setGuarantorName(guarantorName);
    loan.setGuarantorPhone(guarantorPhone);
    loan.setGuarantorId(guarantorId);
    loan.setGuarantorRelationship(guarantorRelationship);
    loan.setStatus(Loan.LoanStatus.PENDING);
    loan.setDisbursementDate(disbursementDate);
    loan.setFirstRepaymentDate(firstRepaymentDate);
    loan.setStartDate(disbursementDate);
    loan.setDueDate(dueDateCalculated);

    loanRepository.save(loan);

    return "redirect:/admin/dashboard";
}

    
    @PostMapping("/admin/deactivate-member/{id}")
    public String deactivateMember(@PathVariable Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found"));

        user.setEnabled(false);
        userRepository.save(user);

        return "redirect:/admin/dashboard";
    }

    @PostMapping("/admin/activate-member/{id}")
    public String activateMember(@PathVariable Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found"));

        user.setEnabled(true);
        userRepository.save(user);

        return "redirect:/admin/dashboard";
    }
    
    @PostMapping("/admin/reset-password/{id}")
    @ResponseBody
    public String resetPassword(@PathVariable Long id) { return null;}


    @GetMapping("/admin/member/{id}")
    public String viewMemberProfile(@PathVariable Long id, Model model) {
        User member = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Member not found"));

        List<Loan> loans = loanRepository.findByMember(member);
        
        List<Loan> recentLoans =
                loanRepository.findTop5ByMemberOrderByStartDateDesc(member);

        long totalLoans =
                loanRepository.countByMember(member);

        // Optional summary
        BigDecimal totalLoanAmount = loans.stream()
                .map(Loan::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalOutstanding = loans.stream()
        .filter(l -> {
            String uiStatus = l.getUiStatus(); // returns "active", "overdue", "completed", "approved", "pending", "rejected"
            return "active".equals(uiStatus) || "overdue".equals(uiStatus) || "approved".equals(uiStatus);
        })
        .map(Loan::getOutstandingBalance)
        .reduce(BigDecimal.ZERO, BigDecimal::add);
        
        List<String> loanLabels = loans.stream()
        .map(l -> "LN-" + l.getId())
        .toList();

        List<BigDecimal> loanAmounts = loans.stream()
                .map(Loan::getAmount)
                .toList();

        List<BigDecimal> outstandingBalances = loans.stream()
                .map(Loan::getOutstandingBalance)
                .toList();

        model.addAttribute("loanLabels", loanLabels);
        model.addAttribute("loanAmounts", loanAmounts);
        model.addAttribute("outstandingBalances", outstandingBalances);
        model.addAttribute("member", member);
        model.addAttribute("loans", loans);
        model.addAttribute("totalLoanAmount", totalLoanAmount);
        model.addAttribute("totalOutstanding", totalOutstanding);
        model.addAttribute("member", member);
        model.addAttribute("loans", recentLoans);      // ONLY 5
        model.addAttribute("totalLoans", totalLoans);

        return "admin_member_profile"; // Thymeleaf template
    }

    @GetMapping("/admin/member/edit/{id}")
    public String editMember(@PathVariable Long id, Model model) {
        User member = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Member not found"));
        model.addAttribute("member", member);
        return "admin_edit_member";
    }

    @PostMapping("/admin/member/edit/{id}")
    public String saveMember(@PathVariable Long id, @ModelAttribute("member") User memberFromForm) {
        User existingMember = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Member not found"));

        // Update fields
        existingMember.setFullName(memberFromForm.getFullName());
        existingMember.setEmail(memberFromForm.getEmail());
        existingMember.setPhoneNumber(memberFromForm.getPhoneNumber());
        existingMember.setIdNumber(memberFromForm.getIdNumber());
        existingMember.setEmployement(memberFromForm.getEmployement());
        existingMember.setMonthlyIncome(memberFromForm.getMonthlyIncome());
        existingMember.setAddress(memberFromForm.getAddress());

        userRepository.save(existingMember);
        return "redirect:/admin/member/" + id + "?success=updated";
    }

    @GetMapping("/admin/member/message/{id}")
    public String messageMember(@PathVariable Long id, Model model) {
        User member = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Member not found"));
        Loan loan = loanRepository.findTopByMemberIdOrderByIdDesc(id)
        .orElse(null);

        model.addAttribute("member", member);
        model.addAttribute("memberName", member.getFullName());
        model.addAttribute("loanAmount", loan.getAmount());
        model.addAttribute("interestRate", loan.getInterestRate());
        model.addAttribute("repaymentPeriod", loan.getLoanTerm());

        return "admin_send_message";
    }

    @PostMapping("/admin/member/message/{id}")
    public String sendMessage(@PathVariable Long id,
                              @RequestParam String content,
                              @RequestParam String subject,
                              @RequestParam(required = false) String messageType,
                              @RequestParam(required = false) String priority,
                              @RequestParam(required = false) MultipartFile[] attachments) {
        User member = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Member not found"));

        // Send SMS if selected
        if ("sms".equalsIgnoreCase(messageType)) {
            smsService.sendSms(member.getPhoneNumber(), content);
        }

        // Send email if selected
        if ("email".equalsIgnoreCase(messageType)) {
            notificationService.notifyUser(member, content);
            if (attachments != null && attachments.length > 0) {
                // Loop through attachments and attach to email (if your mailSender supports it)
            }
        }

        // Optionally, system notification
        if ("system".equalsIgnoreCase(messageType)) {
            notificationService.notifyUser(member, content);
            
        }
         

        
        return "redirect:/admin/member/" + id;
    }

    @GetMapping("/admin/loan/new/{memberId}")
    public String newLoanForm(@PathVariable Long memberId, Model model) {
        User member = userRepository.findById(memberId)
                .orElseThrow(() -> new RuntimeException("Member not found"));
            if (!member.isEnabled()) {
            return "redirect:/admin/member/" + memberId + "?error=inactive-member";
        }
            List<Loan> memberLoans = loanRepository.findByMember(member);
            boolean hasActiveOrOverdueLoan = memberLoans.stream()
                    .anyMatch(loan -> {
                        String uiStatus = loan.getUiStatus();
                        return "active".equals(uiStatus) || 
                               "overdue".equals(uiStatus) || 
                               "approved".equals(uiStatus) ||
                               LoanStatus.APPROVED.equals(loan.getStatus()); /*||
                               LoanStatus.ACTIVE.equals(loan.getStatus()) ||
                               LoanStatus.OVERDUE.equals(loan.getStatus()); */
                    });

    if (hasActiveOrOverdueLoan) {
        return "redirect:/admin/member/" + memberId + "?error=active-loan-exists";
    }
        model.addAttribute("member", member);
        model.addAttribute("memberLoans", memberLoans); // For display in template
        return "admin_add_loan";
    }

   @PostMapping("/admin/loan/new/{memberId}")
    public String submitLoan(@PathVariable Long memberId,
                             @RequestParam Double amount,
                             @RequestParam String loanType,
                             @RequestParam Integer repaymentPeriod,
                             @RequestParam(required = false) String purpose,
                             @RequestParam(required = false) String collateral,
                             @RequestParam(required = false) String guarantorName,
                             @RequestParam(required = false) String guarantorPhone,
                             @RequestParam(required = false) String guarantorId,
                             @RequestParam(required = false) String guarantorRelationship) {

        return addLoan(memberId, amount, loanType, repaymentPeriod, purpose, collateral,
                       guarantorName, guarantorPhone, guarantorId, guarantorRelationship);
    }

    @GetMapping("/admin/member/transactions/{id}")
    public String viewTransactions(@PathVariable Long id, Model model) {
        User member = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Member not found"));
        List<Loan> loans = loanRepository.findByMember(member);
        model.addAttribute("member", member);
        model.addAttribute("loans", loans);
        return "admin_member_transactions";
    }
    @GetMapping("/admin/member/statement/{id}")
    public String generateStatement(@PathVariable Long id, Model model) {
        User member = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Member not found"));
        List<Loan> loans = loanRepository.findByMember(member);
        model.addAttribute("member", member);
        model.addAttribute("loans", loans != null ? loans : Collections.emptyList());

        // Later you can integrate JasperReports or PDF generation
        return "admin_member_statement"; 
    }
    
    @GetMapping("/admin/member/statement/pdf/{id}")
    public ResponseEntity<byte[]> generateStatementPdf(@PathVariable Long id) throws Exception {

        User member = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Member not found"));

        List<Loan> loans = loanRepository.findByMember(member);

        // Load JRXML
        InputStream reportStream =
                getClass().getResourceAsStream("/reports/member_statement.jrxml");

        JasperReport jasperReport = JasperCompileManager.compileReport(reportStream);

        // Parameters
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("memberName", member.getFullName());
        parameters.put("memberId", member.getId());

        // Data source
        JRBeanCollectionDataSource dataSource =
                new JRBeanCollectionDataSource(loans);

        JasperPrint jasperPrint =
                JasperFillManager.fillReport(jasperReport, parameters, dataSource);

        byte[] pdfBytes =
                JasperExportManager.exportReportToPdf(jasperPrint);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=member-statement-" + id + ".pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdfBytes);
    }
    
    @GetMapping("/admin/member/{id}/loans")
    public String viewAllLoans(@PathVariable Long id, Model model) {

        User member = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Member not found"));

        List<Loan> loans =
                loanRepository.findByMemberOrderByStartDateDesc(member);

        model.addAttribute("member", member);
        model.addAttribute("loans", loans);

        return "admin_member_loans";
    }
    
    @GetMapping("/admin/loan/{id}")
    public String viewLoan(@PathVariable Long id, Model model) {

        Loan loan = loanRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Loan not found"));

        model.addAttribute("loan", loan);
        model.addAttribute("member", loan.getMember());
        model.addAttribute("totalPaid", loan.getPaidAmount());

        return "admin_loan_details";
    }
    
    @GetMapping("/admin/loan/edit/{id}")
    public String editLoanForm(@PathVariable Long id, Model model) {

        Loan loan = loanRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Loan not found"));

        model.addAttribute("loan", loan);
        model.addAttribute("member", loan.getMember());

        return "admin_edit_loan";
    }

    @GetMapping("/admin/savings/{memberId}")
    public String viewSavings(@PathVariable Long memberId, Model model) {
        User member = userRepository.findById(memberId)
                .orElseThrow(() -> new RuntimeException("Member not found"));
        var accountOpt = savingsService.findByMember(member);
        model.addAttribute("member", member);
        if (accountOpt.isPresent()) {
            var account = accountOpt.get();
            model.addAttribute("account", account);
            model.addAttribute("transactions", savingsService.getRecentTransactions(account));
        }
        return "admin_savings";
    }

    @PostMapping("/admin/savings/open/{memberId}")
    public String openSavingsAccount(@PathVariable Long memberId) {
        User member = userRepository.findById(memberId)
                .orElseThrow(() -> new RuntimeException("Member not found"));
        savingsService.openAccount(member);
        return "redirect:/admin/savings/" + memberId;
    }

    @PostMapping("/admin/savings/deposit/{memberId}")
    public String depositSavings(@PathVariable Long memberId,
                                  @RequestParam BigDecimal amount,
                                  @RequestParam(required = false) String description) {
        User member = userRepository.findById(memberId)
                .orElseThrow(() -> new RuntimeException("Member not found"));
        var account = savingsService.findByMember(member)
                .orElseThrow(() -> new RuntimeException("No savings account for this member"));
        savingsService.deposit(account, amount, description);
        return "redirect:/admin/savings/" + memberId;
    }

    @PostMapping("/admin/savings/withdraw/{memberId}")
    public String withdrawSavings(@PathVariable Long memberId,
                                   @RequestParam BigDecimal amount,
                                   @RequestParam(required = false) String description) {
        User member = userRepository.findById(memberId)
                .orElseThrow(() -> new RuntimeException("Member not found"));
        var account = savingsService.findByMember(member)
                .orElseThrow(() -> new RuntimeException("No savings account for this member"));
        savingsService.withdraw(account, amount, description);
        return "redirect:/admin/savings/" + memberId;
    }

    @PostMapping("/admin/loan/edit/{id}")
    public String updateLoan(
            @PathVariable Long id,
            @ModelAttribute("loan") Loan formLoan
    ) {
        Loan loan = loanRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Loan not found"));

        // Editable fields only
        loan.setLoanType(formLoan.getLoanType());
        loan.setPurpose(formLoan.getPurpose());
        loan.setCollateral(formLoan.getCollateral());
        loan.setDueDate(formLoan.getDueDate());
        loan.setStatus(formLoan.getStatus());

        loanRepository.save(loan);

        return "redirect:/admin/loan/" + id + "?success=updated";
    }



}

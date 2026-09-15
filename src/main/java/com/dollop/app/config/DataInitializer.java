package com.dollop.app.config;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import com.dollop.app.entity.AuditLog;
import com.dollop.app.entity.Company;
import com.dollop.app.entity.Deal;
import com.dollop.app.entity.Lead;
import com.dollop.app.entity.Permission;
import com.dollop.app.entity.Role;
import com.dollop.app.entity.Sale;
import com.dollop.app.entity.Target;
import com.dollop.app.entity.User;

import com.dollop.app.repository.AuditLogRepository;
import com.dollop.app.repository.CompanyRepository;
import com.dollop.app.repository.DealRepository;
import com.dollop.app.repository.LeadRepository;
import com.dollop.app.repository.PermissionRepository;
import com.dollop.app.repository.RoleRepository;
import com.dollop.app.repository.SaleRepository;
import com.dollop.app.repository.TargetRepository;
import com.dollop.app.repository.UserRepository;

@Component
public class DataInitializer implements CommandLineRunner {

    @Autowired private PermissionRepository permissionRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private CompanyRepository companyRepository;
    @Autowired private LeadRepository leadRepository;
    @Autowired private DealRepository dealRepository;
    @Autowired private SaleRepository saleRepository;
    @Autowired private TargetRepository targetRepository;
    @Autowired private AuditLogRepository auditLogRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        // 1. Create permissions (if not exist)
        String[] permissionCodes = {
            "LEAD_CREATE", "LEAD_VIEW", "LEAD_UPDATE", "LEAD_DELETE",
            "DEAL_CREATE", "DEAL_VIEW", "DEAL_UPDATE", "DEAL_DELETE",
            "SALE_CREATE", "SALE_VIEW", "SALE_UPDATE", "SALE_DELETE",
            "TARGET_CREATE", "TARGET_VIEW", "TARGET_UPDATE", "TARGET_DELETE",
            "USER_CREATE", "USER_VIEW", "USER_UPDATE", "USER_DELETE",
            "ROLE_CREATE", "ROLE_VIEW", "ROLE_UPDATE", "ROLE_DELETE",
            "REPORT_VIEW", "AUDIT_VIEW"
        };
        for (String code : permissionCodes) {
            if (permissionRepository.findByPermissionCode(code).isEmpty()) {
                Permission p = new Permission();
                p.setPermissionCode(code);
                p.setDescription(code.replace("_", " "));
                permissionRepository.save(p);
            }
        }

        // 2. Create SUPER_ADMIN role (if not exists)
        Role superAdminRole = roleRepository.findByCompanyIdAndRoleName(null, "SUPER_ADMIN")
                .orElseGet(() -> {
                    Role role = new Role();
                    role.setCompanyId(null);
                    role.setRoleName("SUPER_ADMIN");
                    role.setDescription("System Super Administrator");
                    return roleRepository.save(role);
                });
        if (superAdminRole.getPermissions().isEmpty()) {
            superAdminRole.setPermissions(new HashSet<>(permissionRepository.findAll()));
            roleRepository.save(superAdminRole);
        }

        // 3. Create Companies
        Company existingDollop = companyRepository.findByName("Dollop Infotech").orElse(null);
        if (existingDollop == null) {
            Company c = new Company();
            c.setName("Dollop Infotech");
            c.setSubscriptionPlan("ENTERPRISE");
            c.setStatus("ACTIVE");
            existingDollop = companyRepository.save(c);
        } else if (!"ACTIVE".equals(existingDollop.getStatus())) {
            existingDollop.setStatus("ACTIVE");
            existingDollop = companyRepository.save(existingDollop);
        }
        final Company dollop = existingDollop;

        if (companyRepository.findByName("TechVanguard Solutions").isEmpty()) {
            Company c = new Company();
            c.setName("TechVanguard Solutions");
            c.setSubscriptionPlan("PRO");
            c.setStatus("ACTIVE");
            companyRepository.save(c);
        }

        if (companyRepository.findByName("Apex Global Corp").isEmpty()) {
            Company c = new Company();
            c.setName("Apex Global Corp");
            c.setSubscriptionPlan("ENTERPRISE");
            c.setStatus("ACTIVE");
            companyRepository.save(c);
        }

        // 4. Create default roles for Dollop Infotech
        String[] roleNames = {"COMPANY_ADMIN", "SALES_MANAGER", "SALES_EXECUTIVE", "VIEWER"};
        for (String roleName : roleNames) {
            if (roleRepository.findByCompanyIdAndRoleName(dollop.getId(), roleName).isEmpty()) {
                Role role = new Role();
                role.setCompanyId(dollop.getId());
                role.setRoleName(roleName);
                role.setDescription(roleName.replace("_", " ") + " role");
                role = roleRepository.save(role);

                Set<Permission> perms = new HashSet<>();
                if ("COMPANY_ADMIN".equals(roleName)) {
                    perms = new HashSet<>(permissionRepository.findAll());
                    perms.removeIf(p -> p.getPermissionCode().equals("AUDIT_VIEW"));
                } else if ("SALES_MANAGER".equals(roleName)) {
                    perms = permissionRepository.findAll().stream()
                            .filter(p -> p.getPermissionCode().matches("LEAD_(VIEW|UPDATE)|DEAL_(VIEW|UPDATE)|SALE_(VIEW|UPDATE)|TARGET_(CREATE|VIEW|UPDATE)|USER_VIEW|REPORT_VIEW"))
                            .collect(java.util.stream.Collectors.toSet());
                } else if ("SALES_EXECUTIVE".equals(roleName)) {
                    perms = permissionRepository.findAll().stream()
                            .filter(p -> p.getPermissionCode().matches("LEAD_(CREATE|VIEW|UPDATE)|DEAL_(CREATE|VIEW|UPDATE)|SALE_(CREATE|VIEW|UPDATE)|TARGET_VIEW|REPORT_VIEW"))
                            .collect(java.util.stream.Collectors.toSet());
                } else if ("VIEWER".equals(roleName)) {
                    perms = permissionRepository.findAll().stream()
                            .filter(p -> p.getPermissionCode().equals("REPORT_VIEW"))
                            .collect(java.util.stream.Collectors.toSet());
                }
                role.setPermissions(perms);
                roleRepository.save(role);
            }
        }

        Role companyAdminRole = roleRepository.findByCompanyIdAndRoleName(dollop.getId(), "COMPANY_ADMIN").orElse(null);
        Role salesManagerRole = roleRepository.findByCompanyIdAndRoleName(dollop.getId(), "SALES_MANAGER").orElse(null);
        Role salesExecutiveRole = roleRepository.findByCompanyIdAndRoleName(dollop.getId(), "SALES_EXECUTIVE").orElse(null);
        Role viewerRole = roleRepository.findByCompanyIdAndRoleName(dollop.getId(), "VIEWER").orElse(null);

        // 5. Create Super Admin user
        User superAdmin = userRepository.findByEmail("super@admin.com").orElseGet(() -> {
            User u = new User();
            u.setCompany(dollop);
            u.setName("Super Administrator");
            u.setEmail("super@admin.com");
            u.setPassword(passwordEncoder.encode("Admin@123"));
            u.setPhone("+91 9876543210");
            u.setStatus("ACTIVE");
            u.setRoles(new HashSet<>(Arrays.asList(superAdminRole)));
            u.setPermissions(new HashSet<>(permissionRepository.findAll()));
            return userRepository.save(u);
        });
        superAdmin.setStatus("ACTIVE");
        superAdmin.setPassword(passwordEncoder.encode("Admin@123"));
        superAdmin.setRoles(new HashSet<>(Arrays.asList(superAdminRole)));
        userRepository.save(superAdmin);

        // 6. Create Company Admin user (singhsaastha1@gmail.com)
        User companyAdmin = userRepository.findByEmail("singhsaastha1@gmail.com").orElseGet(() -> {
            User u = new User();
            u.setCompany(dollop);
            u.setName("Aastha Singh");
            u.setEmail("singhsaastha1@gmail.com");
            u.setPassword(passwordEncoder.encode("Admin@123"));
            u.setPhone("+91 9123456789");
            u.setStatus("ACTIVE");
            if (companyAdminRole != null) {
                u.setRoles(new HashSet<>(Arrays.asList(companyAdminRole)));
                u.setPermissions(new HashSet<>(companyAdminRole.getPermissions()));
            }
            return userRepository.save(u);
        });
        companyAdmin.setStatus("ACTIVE");
        companyAdmin.setCompany(dollop);
        companyAdmin.setPassword(passwordEncoder.encode("Admin@123"));
        if (companyAdminRole != null) {
            companyAdmin.setRoles(new HashSet<>(Arrays.asList(companyAdminRole)));
        }
        companyAdmin = userRepository.save(companyAdmin);

        // 7. Create Sales Manager
        User salesManager = userRepository.findByEmail("vikram.sharma@dollop.com").orElseGet(() -> {
            User u = new User();
            u.setCompany(dollop);
            u.setName("Vikram Sharma");
            u.setEmail("vikram.sharma@dollop.com");
            u.setPassword(passwordEncoder.encode("Admin@123"));
            u.setPhone("+91 9876500001");
            u.setStatus("ACTIVE");
            if (salesManagerRole != null) {
                u.setRoles(new HashSet<>(Arrays.asList(salesManagerRole)));
                u.setPermissions(new HashSet<>(salesManagerRole.getPermissions()));
            }
            return userRepository.save(u);
        });
        salesManager.setStatus("ACTIVE");
        salesManager.setPassword(passwordEncoder.encode("Admin@123"));
        salesManager = userRepository.save(salesManager);

        // 8. Create Sales Executives
        User rep1 = userRepository.findByEmail("rahul.verma@dollop.com").orElseGet(() -> {
            User u = new User();
            u.setCompany(dollop);
            u.setName("Rahul Verma");
            u.setEmail("rahul.verma@dollop.com");
            u.setPassword(passwordEncoder.encode("Admin@123"));
            u.setPhone("+91 9876500002");
            u.setStatus("ACTIVE");
            if (salesExecutiveRole != null) {
                u.setRoles(new HashSet<>(Arrays.asList(salesExecutiveRole)));
                u.setPermissions(new HashSet<>(salesExecutiveRole.getPermissions()));
            }
            return userRepository.save(u);
        });
        rep1.setStatus("ACTIVE");
        rep1.setPassword(passwordEncoder.encode("Admin@123"));
        rep1 = userRepository.save(rep1);

        User rep2 = userRepository.findByEmail("priya.singh@dollop.com").orElseGet(() -> {
            User u = new User();
            u.setCompany(dollop);
            u.setName("Priya Singh");
            u.setEmail("priya.singh@dollop.com");
            u.setPassword(passwordEncoder.encode("Admin@123"));
            u.setPhone("+91 9876500003");
            u.setStatus("ACTIVE");
            if (salesExecutiveRole != null) {
                u.setRoles(new HashSet<>(Arrays.asList(salesExecutiveRole)));
                u.setPermissions(new HashSet<>(salesExecutiveRole.getPermissions()));
            }
            return userRepository.save(u);
        });
        rep2.setStatus("ACTIVE");
        rep2.setPassword(passwordEncoder.encode("Admin@123"));
        rep2 = userRepository.save(rep2);

        // 9. Create Viewer
        User viewer = userRepository.findByEmail("viewer@dollop.com").orElseGet(() -> {
            User u = new User();
            u.setCompany(dollop);
            u.setName("Audit Observer");
            u.setEmail("viewer@dollop.com");
            u.setPassword(passwordEncoder.encode("Admin@123"));
            u.setPhone("+91 9876500004");
            u.setStatus("ACTIVE");
            if (viewerRole != null) {
                u.setRoles(new HashSet<>(Arrays.asList(viewerRole)));
                u.setPermissions(new HashSet<>(viewerRole.getPermissions()));
            }
            return userRepository.save(u);
        });
        viewer.setStatus("ACTIVE");
        viewer.setPassword(passwordEncoder.encode("Admin@123"));
        userRepository.save(viewer);

        // 10. Seed Leads (if none exist)
        if (leadRepository.count() == 0) {
            List<Lead> sampleLeads = Arrays.asList(
                createLead(dollop, rep1, "Cloud ERP Modernization", "amit.patel@horizontech.com", "+91 9811122233", "LINKEDIN", "QUALIFIED"),
                createLead(dollop, rep2, "AI Sales Pipeline Automation", "sarah.connor@cyberdyne.io", "+91 9822233344", "WEBSITE", "QUALIFIED"),
                createLead(dollop, rep1, "Financial Telemetry Platform", "rajesh.gupta@fintechcorp.in", "+91 9833344455", "REFERRAL", "CONTACTED"),
                createLead(dollop, rep2, "Healthcare Patient Portal", "dr.anita@apollocare.org", "+91 9844455566", "WEBSITE", "NEW"),
                createLead(dollop, rep1, "IoT Logistics Tracking Suite", "karan.malhotra@safexpress.in", "+91 9855566677", "COLD_OUTREACH", "QUALIFIED"),
                createLead(dollop, rep2, "Retail Omnichannel Engine", "pooja.sharma@reliancebrands.com", "+91 9866677788", "LINKEDIN", "QUALIFIED"),
                createLead(dollop, rep1, "Mobile Banking Security Gateway", "sunil.joshi@hdfcbank.com", "+91 9877788899", "REFERRAL", "NEW"),
                createLead(dollop, rep2, "Cyber Compliance Audit Suite", "neha.reddy@wipro.com", "+91 9888899900", "WEBSITE", "CONTACTED"),
                createLead(dollop, rep1, "HR Talent Analytics Suite", "manoj.tiwari@tcs.com", "+91 9899900011", "LINKEDIN", "QUALIFIED"),
                createLead(dollop, rep2, "Enterprise SaaS Middleware", "deepak.verma@infosys.com", "+91 9900011122", "REFERRAL", "LOST")
            );
            leadRepository.saveAll(sampleLeads);
        }

        // 11. Seed Deals (if none exist)
        List<Lead> existingLeads = leadRepository.findAll();
        if (dealRepository.count() == 0 && !existingLeads.isEmpty()) {
            Deal d1 = createDeal(dollop, existingLeads.get(0), rep1, "PROPOSAL", 1850000.0, LocalDateTime.now().plusDays(15));
            Deal d2 = createDeal(dollop, existingLeads.get(1), rep2, "PROPOSAL", 1200000.0, LocalDateTime.now().plusDays(20));
            Deal d3 = createDeal(dollop, existingLeads.get(2), rep1, "NEGOTIATION", 4500000.0, LocalDateTime.now().plusDays(7));
            Deal d4 = createDeal(dollop, existingLeads.get(4), rep2, "NEGOTIATION", 2400000.0, LocalDateTime.now().plusDays(10));
            Deal d5 = createDeal(dollop, existingLeads.get(5), rep1, "CLOSED_WON", 6200000.0, LocalDateTime.now().minusDays(3));
            Deal d6 = createDeal(dollop, existingLeads.get(8), rep2, "CLOSED_WON", 3800000.0, LocalDateTime.now().minusDays(1));
            Deal d7 = createDeal(dollop, existingLeads.size() > 6 ? existingLeads.get(6) : existingLeads.get(0), rep1, "CLOSED_WON", 1550000.0, LocalDateTime.now().minusDays(5));
            Deal d8 = createDeal(dollop, existingLeads.size() > 9 ? existingLeads.get(9) : existingLeads.get(0), rep2, "CLOSED_LOST", 900000.0, LocalDateTime.now().minusDays(10));

            List<Deal> savedDeals = dealRepository.saveAll(Arrays.asList(d1, d2, d3, d4, d5, d6, d7, d8));

            // 12. Seed Sales for CLOSED_WON deals
            if (saleRepository.count() == 0) {
                Sale s1 = createSale(dollop, savedDeals.get(4), 6200000.0, "PAID", "INV-2026-001");
                Sale s2 = createSale(dollop, savedDeals.get(5), 3800000.0, "PAID", "INV-2026-002");
                Sale s3 = createSale(dollop, savedDeals.get(6), 1550000.0, "PAID", "INV-2026-003");
                saleRepository.saveAll(Arrays.asList(s1, s2, s3));
            }
        }

        // 13. Seed Sales Targets (if none exist)
        if (targetRepository.count() == 0) {
            int currentMonth = LocalDateTime.now().getMonthValue();
            int currentYear = LocalDateTime.now().getYear();

            Target t1 = createTarget(dollop, rep1, currentMonth, currentYear, 2500000.0);
            Target t2 = createTarget(dollop, rep2, currentMonth, currentYear, 2500000.0);
            Target t3 = createTarget(dollop, rep1, currentMonth > 1 ? currentMonth - 1 : 12, currentYear, 2000000.0);
            Target t4 = createTarget(dollop, rep2, currentMonth > 1 ? currentMonth - 1 : 12, currentYear, 2000000.0);
            targetRepository.saveAll(Arrays.asList(t1, t2, t3, t4));
        }

        // 14. Seed Audit Logs (if none exist)
        if (auditLogRepository.count() == 0) {
            AuditLog a1 = new AuditLog(null, superAdmin.getId(), dollop.getId(), "REGISTER_COMPANY", "Company", dollop.getId(), LocalDateTime.now().minusDays(30));
            AuditLog a2 = new AuditLog(null, companyAdmin.getId(), dollop.getId(), "CREATE_USER", "User", rep1.getId(), LocalDateTime.now().minusDays(20));
            AuditLog a3 = new AuditLog(null, rep1.getId(), dollop.getId(), "CREATE_LEAD", "Lead", 1L, LocalDateTime.now().minusDays(10));
            AuditLog a4 = new AuditLog(null, rep1.getId(), dollop.getId(), "ADVANCE_STAGE", "Deal", 5L, LocalDateTime.now().minusDays(3));
            auditLogRepository.saveAll(Arrays.asList(a1, a2, a3, a4));
        }
    }

    private Lead createLead(Company company, User assignedTo, String name, String email, String phone, String source, String status) {
        Lead l = new Lead();
        l.setCompany(company);
        l.setAssignedTo(assignedTo);
        l.setName(name);
        l.setEmail(email);
        l.setPhone(phone);
        l.setSource(source);
        l.setStatus(status);
        return l;
    }

    private Deal createDeal(Company company, Lead lead, User assignedTo, String stage, Double expectedAmount, LocalDateTime closingDate) {
        Deal d = new Deal();
        d.setCompany(company);
        d.setLead(lead);
        d.setAssignedTo(assignedTo);
        d.setDealStage(stage);
        d.setExpectedAmount(expectedAmount);
        d.setClosingDate(closingDate);
        return d;
    }

    private Sale createSale(Company company, Deal deal, Double amount, String status, String invoiceNumber) {
        Sale s = new Sale();
        s.setCompany(company);
        s.setDeal(deal);
        s.setSaleAmount(amount);
        s.setPaymentStatus(status);
        s.setInvoiceNumber(invoiceNumber);
        s.setSaleDate(LocalDateTime.now().minusDays(2));
        return s;
    }

    private Target createTarget(Company company, User user, Integer month, Integer year, Double amount) {
        Target t = new Target();
        t.setCompany(company);
        t.setUser(user);
        t.setTargetMonth(month);
        t.setTargetYear(year);
        t.setTargetAmount(amount);
        return t;
    }
}
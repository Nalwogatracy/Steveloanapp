
package com.sacco.loanapp.config;

import com.sacco.loanapp.model.Role;
import com.sacco.loanapp.model.User;
import com.sacco.loanapp.repository.RoleRepository;
import com.sacco.loanapp.repository.UserRepository;
import java.util.Set;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class DataInitializer implements CommandLineRunner {

    private final RoleRepository roleRepo;
    private final UserRepository userRepo;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(RoleRepository roleRepo, UserRepository userRepo, PasswordEncoder passwordEncoder) {
        this.roleRepo = roleRepo;
        this.userRepo = userRepo;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) throws Exception {
        if (roleRepo.findAll().isEmpty()) {
            Role adminRole = new Role();
            adminRole.setName("ADMIN");
            Role memberRole = new Role();
            memberRole.setName("MEMBER");
            roleRepo.save(adminRole);
            roleRepo.save(memberRole);
        }

        if (userRepo.findByEmail("admin@sacco.com").isEmpty()) {
            User admin = new User();
            admin.setFullName("Super Admin");
            admin.setEmail("admin@sacco.com");
            admin.setPassword(passwordEncoder.encode("admin123"));
            admin.setEnabled(true);
            admin.setRoles(Set.of(roleRepo.findByName("ADMIN").get()));
            userRepo.save(admin);
        }
    }
}

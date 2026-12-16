package com.bookshelf.bookshelfapi.config;

import com.bookshelf.bookshelfapi.model.AppUser;
import com.bookshelf.bookshelfapi.repository.AppUserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

// Ensures the homework staff account exists in the database (runs even when book data already exists)
@Configuration
public class StaffUserSeeder {

    private static final Logger log = LoggerFactory.getLogger(StaffUserSeeder.class);

    @Bean
    public CommandLineRunner seedStaffUser(
            AppUserRepository appUserRepository,
            PasswordEncoder passwordEncoder,
            SecurityProperties securityProperties) {
        return args -> {
            String username = securityProperties.staffUsername();
            if (appUserRepository.existsByUsernameIgnoreCase(username)) {
                log.info("Staff user '{}' already exists in the database", username);
                return;
            }

            String hash = passwordEncoder.encode(securityProperties.staffPassword());
            appUserRepository.save(new AppUser(username, hash, "STAFF"));
            log.info("Seeded staff user '{}' (password hashed with BCrypt)", username);
        };
    }
}

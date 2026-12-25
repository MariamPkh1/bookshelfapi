package com.bookshelf.bookshelfapi.service;

import com.bookshelf.bookshelfapi.logging.LogSupport;
import com.bookshelf.bookshelfapi.repository.AppUserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

// Loads staff credentials from PostgreSQL instead of an in-memory user list
@Service
public class DatabaseUserDetailsService implements UserDetailsService {

    private static final Logger log = LoggerFactory.getLogger(DatabaseUserDetailsService.class);

    private final AppUserRepository appUserRepository;

    public DatabaseUserDetailsService(AppUserRepository appUserRepository) {
        this.appUserRepository = appUserRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        return appUserRepository.findByUsernameIgnoreCase(username)
                .map(user -> {
                    log.debug("Loaded staff account '{}'", LogSupport.safe(user.getUsername()));
                    return (UserDetails) user;
                })
                .orElseThrow(() -> {
                    log.debug("No staff account named '{}'", LogSupport.safe(username));
                    return new UsernameNotFoundException("User not found: " + username);
                });
    }
}

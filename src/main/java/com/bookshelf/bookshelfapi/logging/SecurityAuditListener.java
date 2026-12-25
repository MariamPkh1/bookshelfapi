package com.bookshelf.bookshelfapi.logging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.event.AbstractAuthenticationFailureEvent;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.stereotype.Component;

// HTTP Basic authenticates on every request, so successes are DEBUG.
// Only the username and the failure type are logged; credentials are never written.
@Component
public class SecurityAuditListener {

    private static final Logger log = LoggerFactory.getLogger(SecurityAuditListener.class);

    @EventListener
    public void onSuccess(AuthenticationSuccessEvent event) {
        log.debug("Authentication succeeded for user '{}'", LogSupport.safe(event.getAuthentication().getName()));
    }

    @EventListener
    public void onFailure(AbstractAuthenticationFailureEvent event) {
        log.warn("Authentication failed for user '{}' ({})",
                LogSupport.safe(event.getAuthentication().getName()),
                event.getException().getClass().getSimpleName());
    }
}

package com.chiranjeeva.portfolio.contact;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ContactService {

    private static final Logger log = LoggerFactory.getLogger(ContactService.class);

    private final ContactMessageRepository repository;
    private final ResendEmailService emailService;

    public ContactService(ContactMessageRepository repository, ResendEmailService emailService) {
        this.repository = repository;
        this.emailService = emailService;
    }

    /** Persist first; email delivery runs asynchronously so SMTP/API delays cannot hold the contact request open. */
    @Transactional
    public void receive(ContactRequest request) {
        ContactMessage saved = repository.save(
                new ContactMessage(request.name().trim(), request.email().trim(), request.message().trim()));
        log.info("Contact message #{} stored", saved.getId());
        emailService.sendContactNotification(saved.getName(), saved.getEmail(), saved.getMessage());
    }
}

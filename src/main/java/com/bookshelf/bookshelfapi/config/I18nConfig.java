package com.bookshelf.bookshelfapi.config;

import com.bookshelf.bookshelfapi.i18n.ApiLocaleResolver;
import org.springframework.context.MessageSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import org.springframework.web.servlet.LocaleResolver;

@Configuration
public class I18nConfig {

    // DispatcherServlet looks for the bean named localeResolver
    @Bean
    public LocaleResolver localeResolver() {
        return new ApiLocaleResolver();
    }

    // Bean Validation reads {key} messages from the same messages*.properties bundles
    @Bean
    public LocalValidatorFactoryBean validator(MessageSource messageSource) {
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.setValidationMessageSource(messageSource);
        return validator;
    }
}

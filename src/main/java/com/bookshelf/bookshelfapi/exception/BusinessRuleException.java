package com.bookshelf.bookshelfapi.exception;

// A request that is well-formed but breaks a library rule, e.g. lending a title with no copies left
public class BusinessRuleException extends LocalizedException {
    public BusinessRuleException(String messageKey, Object... args) {
        super(messageKey, args);
    }
}

package com.bookshelf.bookshelfapi.exception;

public class DuplicateResourceException extends LocalizedException {
    public DuplicateResourceException(String messageKey, Object... args) {
        super(messageKey, args);
    }
}

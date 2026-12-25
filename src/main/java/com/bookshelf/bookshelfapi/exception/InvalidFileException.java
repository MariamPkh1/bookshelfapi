package com.bookshelf.bookshelfapi.exception;

public class InvalidFileException extends LocalizedException {
    public InvalidFileException(String messageKey, Object... args) {
        super(messageKey, args);
    }
}

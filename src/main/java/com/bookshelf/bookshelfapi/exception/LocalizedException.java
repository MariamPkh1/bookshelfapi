package com.bookshelf.bookshelfapi.exception;

// Carries a message key and its arguments; GlobalExceptionHandler translates them for the request language.
// getMessage() returns the key, so server logs stay in one language.
public abstract class LocalizedException extends RuntimeException {

    private final String messageKey;
    private final Object[] args;

    protected LocalizedException(String messageKey, Object... args) {
        super(messageKey);
        this.messageKey = messageKey;
        this.args = args == null ? new Object[0] : args.clone();
    }

    public String getMessageKey() {
        return messageKey;
    }

    public Object[] getArgs() {
        return args.clone();
    }
}

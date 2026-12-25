package com.bookshelf.bookshelfapi.exception;

// Bad PATCH field names or values; stays an IllegalArgumentException so existing handling still applies
public class InvalidFieldException extends IllegalArgumentException {

    private final String messageKey;
    private final Object[] args;

    public InvalidFieldException(String messageKey, Object... args) {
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

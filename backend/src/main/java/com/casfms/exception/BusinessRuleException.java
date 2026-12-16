package com.casfms.exception;

/** İstek biçimce doğru ama bir iş kuralına aykırı → 422. */
public class BusinessRuleException extends RuntimeException {

    public BusinessRuleException(String message) {
        super(message);
    }
}

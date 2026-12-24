package com.kberdensen.billing.service;

/** A request that breaks a business rule. The message is shown to the user. */
public class BusinessException extends RuntimeException {
    public BusinessException(String message) {
        super(message);
    }
}

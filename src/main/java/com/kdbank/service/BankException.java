package com.kdbank.service;

/** Something the customer can understand and act on. The message is shown on the page as it is. */
public class BankException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public BankException(String message) {
        super(message);
    }
}

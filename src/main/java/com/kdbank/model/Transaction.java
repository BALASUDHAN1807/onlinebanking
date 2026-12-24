package com.kdbank.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** One line in the passbook. */
public record Transaction(long id, int accountId, Kind kind, BigDecimal amount, BigDecimal balanceAfter,
                          String counterpartyNumber, String counterpartyName, String note,
                          String reference, LocalDateTime createdAt) {

    public boolean credit() {
        return kind.credit();
    }

    public String particulars() {
        return counterpartyName == null ? kind.label() : kind.label() + " " + counterpartyName;
    }
}

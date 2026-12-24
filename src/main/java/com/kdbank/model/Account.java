package com.kdbank.model;

import java.math.BigDecimal;

public record Account(int id, int userId, String number, String type, BigDecimal balance, String status) {

    public boolean frozen() {
        return "FROZEN".equals(status);
    }

    public String typeName() {
        return "SAVINGS".equals(type) ? "Savings" : "Current";
    }
}

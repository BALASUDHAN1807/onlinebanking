package com.kdbank.model;

public enum Kind {
    OPENING("Opening balance", true),
    DEPOSIT("Cash deposit", true),
    WITHDRAWAL("Cash withdrawal", false),
    TRANSFER_OUT("Transfer to", false),
    TRANSFER_IN("Transfer from", true);

    private final String label;
    private final boolean credit;

    Kind(String label, boolean credit) {
        this.label = label;
        this.credit = credit;
    }

    public String label() {
        return label;
    }

    public boolean credit() {
        return credit;
    }
}

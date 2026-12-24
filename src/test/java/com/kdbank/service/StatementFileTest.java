package com.kdbank.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.kdbank.model.Account;
import com.kdbank.model.Kind;
import com.kdbank.model.Transaction;
import com.kdbank.model.User;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;

class StatementFileTest {
    private static final LocalDateTime WHEN = LocalDateTime.of(2026, 1, 15, 12, 0);
    private static final Transaction LINE = new Transaction(1, 1, Kind.TRANSFER_OUT, new BigDecimal("1500.50"),
            new BigDecimal("250000.00"), "601234567897", "Priya \"P\" \u0BAA\u0BBF\u0BB0\u0BBF\u0BAF\u0BBE", "=1+1",
            "KD260115ABCDEFGH", WHEN);

    @Test
    void csvIsQuotedAndSafeForExcel() {
        String csv = new String(StatementFile.csv(List.of(LINE)), StandardCharsets.UTF_8);
        assertTrue(csv.contains("\"'=1+1\""));
        assertTrue(csv.contains("Priya \"\"P\"\""));
        assertTrue(csv.endsWith(",1500.50,,250000.00\r\n"));
    }

    @Test
    void pdfHandlesOtherScriptsAndManyPages() throws IOException {
        User user = new User(1, "bala", "Balasudhan R", "9876543210", null, "", "CUSTOMER", null, 1, WHEN);
        Account account = new Account(1, 1, "501234567895", "SAVINGS", new BigDecimal("250000.00"), "ACTIVE");
        byte[] pdf = StatementFile.pdf(user, account, LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 31),
                Collections.nCopies(60, LINE));
        try (PDDocument doc = PDDocument.load(pdf)) {
            String text = new PDFTextStripper().getText(doc);
            assertEquals(3, doc.getNumberOfPages());
            assertEquals(60, text.split("KD260115ABCDEFGH", -1).length - 1);
            assertTrue(text.contains("2,50,000.00"));
        }
    }
}

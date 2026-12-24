package com.kdbank.service;

import com.kdbank.model.Account;
import com.kdbank.model.Transaction;
import com.kdbank.model.User;
import com.kdbank.util.Format;
import com.kdbank.util.Money;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType1Font;

/** Turns a list of transactions into a file the customer can keep. */
public final class StatementFile {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH);
    private static final float MARGIN = 40;
    private static final float ROW = 26;
    private static final float WIDTH = PDRectangle.A4.getWidth();
    private static final float RIGHT = WIDTH - MARGIN;
    private static final float OUT_EDGE = 385;
    private static final float IN_EDGE = 470;

    private StatementFile() { }

    public static byte[] csv(List<Transaction> lines) {
        StringBuilder out = new StringBuilder("\uFEFFDate,Particulars,Note,Reference,Money out,Money in,Balance\r\n");
        for (Transaction t : lines) {
            out.append(cell(Format.dateTime(t.createdAt()))).append(',')
                    .append(cell(t.particulars())).append(',')
                    .append(cell(t.note())).append(',')
                    .append(cell(t.reference())).append(',')
                    .append(t.credit() ? "" : t.amount().toPlainString()).append(',')
                    .append(t.credit() ? t.amount().toPlainString() : "").append(',')
                    .append(t.balanceAfter().toPlainString()).append("\r\n");
        }
        return out.toString().getBytes(StandardCharsets.UTF_8);
    }

    /** Quotes the value, and stops Excel from running text such as "=HYPERLINK(...)" as a formula. */
    static String cell(String value) {
        String text = value == null ? "" : value;
        if (!text.isEmpty() && "=+-@\t\r".indexOf(text.charAt(0)) >= 0) text = "'" + text;
        return '"' + text.replace("\"", "\"\"") + '"';
    }

    public static byte[] pdf(User user, Account account, LocalDate from, LocalDate to, List<Transaction> lines)
            throws IOException {
        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            doc.getDocumentInformation().setTitle("KDBank statement");
            int next = 0;
            int pageNo = 1;
            do {
                PDPage page = new PDPage(PDRectangle.A4);
                doc.addPage(page);
                try (PDPageContentStream s = new PDPageContentStream(doc, page)) {
                    float y = PDRectangle.A4.getHeight() - 56;
                    if (pageNo == 1) y = heading(s, y, user, account, from, to, lines);
                    y = columns(s, y);
                    if (lines.isEmpty()) text(s, PDType1Font.HELVETICA, 10, MARGIN, y - 16, "No transactions in this period.");
                    while (next < lines.size() && y - ROW > 60) {
                        y = row(s, y, lines.get(next++));
                    }
                    text(s, PDType1Font.HELVETICA, 8, MARGIN, 36, "KDBank is a student demo project. This is not a real bank statement.");
                    right(s, PDType1Font.HELVETICA, 8, RIGHT, 36, "Page " + pageNo++);
                }
            } while (next < lines.size());
            doc.save((OutputStream) out);
            return out.toByteArray();
        }
    }

    private static float heading(PDPageContentStream s, float y, User user, Account account, LocalDate from,
                                 LocalDate to, List<Transaction> lines) throws IOException {
        text(s, PDType1Font.HELVETICA_BOLD, 20, MARGIN, y, "KDBank");
        right(s, PDType1Font.HELVETICA, 11, RIGHT, y, "Account statement");
        y -= 34;
        text(s, PDType1Font.HELVETICA_BOLD, 11, MARGIN, y, fit(user.fullName(), PDType1Font.HELVETICA_BOLD, 11, 300));
        right(s, PDType1Font.HELVETICA, 10, RIGHT, y, DATE.format(from) + " to " + DATE.format(to));
        y -= 15;
        text(s, PDType1Font.HELVETICA, 10, MARGIN, y, account.typeName() + " account " + Format.accountNumber(account.number()));
        BigDecimal in = total(lines, true);
        BigDecimal paidOut = total(lines, false);
        right(s, PDType1Font.HELVETICA, 10, RIGHT, y, "In Rs. " + Money.format(in) + "    Out Rs. " + Money.format(paidOut));
        return y - 32;
    }

    private static BigDecimal total(List<Transaction> lines, boolean credit) {
        return lines.stream().filter(t -> t.credit() == credit).map(Transaction::amount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static float columns(PDPageContentStream s, float y) throws IOException {
        PDFont bold = PDType1Font.HELVETICA_BOLD;
        text(s, bold, 9, MARGIN, y, "Date");
        text(s, bold, 9, 112, y, "Particulars");
        right(s, bold, 9, OUT_EDGE, y, "Money out (Rs.)");
        right(s, bold, 9, IN_EDGE, y, "Money in (Rs.)");
        right(s, bold, 9, RIGHT, y, "Balance (Rs.)");
        line(s, y - 7, 1f);
        return y - 7;
    }

    private static float row(PDPageContentStream s, float y, Transaction t) throws IOException {
        PDFont font = PDType1Font.HELVETICA;
        text(s, font, 9, MARGIN, y - 11, Format.date(t.createdAt()));
        text(s, font, 9, 112, y - 11, fit(t.particulars(), font, 9, 185));
        String detail = t.note() == null ? t.reference() : t.reference() + "  " + t.note();
        text(s, font, 7, 112, y - 20, fit(detail, font, 7, 185));
        right(s, font, 9, t.credit() ? IN_EDGE : OUT_EDGE, y - 11, Money.format(t.amount()));
        right(s, font, 9, RIGHT, y - 11, Money.format(t.balanceAfter()));
        line(s, y - ROW, 0.3f);
        return y - ROW;
    }

    private static void line(PDPageContentStream s, float y, float width) throws IOException {
        s.setLineWidth(width);
        s.moveTo(MARGIN, y);
        s.lineTo(RIGHT, y);
        s.stroke();
    }

    private static void right(PDPageContentStream s, PDFont font, float size, float x, float y, String value)
            throws IOException {
        text(s, font, size, x - width(printable(value), font, size), y, value);
    }

    private static void text(PDPageContentStream s, PDFont font, float size, float x, float y, String value)
            throws IOException {
        s.beginText();
        s.setFont(font, size);
        s.newLineAtOffset(x, y);
        s.showText(printable(value));
        s.endText();
    }

    private static String fit(String value, PDFont font, float size, float max) throws IOException {
        String text = printable(value);
        if (width(text, font, size) <= max) return text;
        while (!text.isEmpty() && width(text + "...", font, size) > max) text = text.substring(0, text.length() - 1);
        return text + "...";
    }

    private static float width(String value, PDFont font, float size) throws IOException {
        return font.getStringWidth(value) / 1000 * size;
    }

    /** The built-in PDF fonts only cover Latin letters. Anything else becomes "?" instead of an error. */
    private static String printable(String value) {
        return value.replaceAll("[^\\x20-\\x7E\\xA1-\\xFF]", "?");
    }
}

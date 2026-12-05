package com.example.expensemanager.ui.transaction;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class ReceiptParserTest {
    @Test
    public void theFinalTotalWinsOverSubtotalCashAndChange() {
        VoiceParser.Result result = ReceiptParser.parse(rows(
                "HIGHLANDS COFFEE",
                "123 Lê Lợi, Q.1 - ĐT 0912345678",
                "Ngày 05/12/2026 10:30",
                "Phin sữa đá 2 x 29.000 58.000",
                "Tổng tiền hàng 58.000",
                "Giảm giá 5.000",
                "Tổng thanh toán 53.000đ",
                "Tiền khách đưa 100.000",
                "Tiền thừa 47.000"));
        assertEquals(53_000, result.amountVnd);
        assertEquals("HIGHLANDS COFFEE", result.note);
    }

    @Test
    public void aLabelAndItsAmountInSeparateColumnsOfOneRow() {
        // ML Kit returns the label column first, then the amount column.
        List<ReceiptParser.Line> lines = new ArrayList<>(Arrays.asList(
                new ReceiptParser.Line("MINI MART", 10, 40),
                new ReceiptParser.Line("TOTAL", 500, 530),
                new ReceiptParser.Line("CASH", 540, 570),
                new ReceiptParser.Line("CHANGE", 580, 610),
                new ReceiptParser.Line("125,000", 502, 528),
                new ReceiptParser.Line("200,000", 541, 569),
                new ReceiptParser.Line("75,000", 582, 608)));
        Collections.shuffle(lines);
        assertEquals(125_000, ReceiptParser.parse(lines).amountVnd);
    }

    @Test
    public void anAmountPrintedUnderItsLabel() {
        assertEquals(1_250_000, ReceiptParser.parse(rows("Điện lực", "Tổng cộng:", "1.250.000,00 VND",
                "Cảm ơn quý khách")).amountVnd);
    }

    @Test
    public void withoutALabelTheLargestAmountIsTaken() {
        VoiceParser.Result result = ReceiptParser.parse(rows("Quán cơm Tấm", "05/12/2026",
                "HĐ 000123", "Cơm sườn 45.000", "Cơm gà 75.000", "120.000"));
        assertEquals(120_000, result.amountVnd);
        assertEquals("Quán cơm Tấm", result.note);
    }

    @Test
    public void numbersThatAreNotMoney() {
        assertEquals(0, ReceiptParser.amount("2026"));
        assertEquals(0, ReceiptParser.amount("0912345678"));
        assertEquals(0, ReceiptParser.amount("12.5"));
        assertEquals(0, ReceiptParser.amount("500"));
        assertEquals(53_000, ReceiptParser.amount("53000"));
        assertEquals(1_250_000, ReceiptParser.amount("1,250,000"));
        assertEquals(0, ReceiptParser.parse(rows("2 ly", "05/12/2026 10:30")).amountVnd);
        assertEquals("", ReceiptParser.parse(Collections.emptyList()).note);
    }

    /** One line per row, 30 px high, in reading order. */
    private static List<ReceiptParser.Line> rows(String... texts) {
        List<ReceiptParser.Line> lines = new ArrayList<>();
        for (int i = 0; i < texts.length; i++) {
            lines.add(new ReceiptParser.Line(texts[i], i * 40, i * 40 + 30));
        }
        return lines;
    }
}

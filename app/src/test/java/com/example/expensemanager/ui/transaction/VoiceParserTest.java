package com.example.expensemanager.ui.transaction;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class VoiceParserTest {

    private static void check(String spoken, long amount, String note) {
        VoiceParser.Result r = VoiceParser.parse(spoken);
        assertEquals(spoken, amount, r.amountVnd);
        assertEquals(spoken, note, r.note);
    }

    @Test
    public void unitsScaleTheNumber() {
        check("ăn trưa 50 nghìn", 50_000, "ăn trưa");
        check("35k cà phê", 35_000, "cà phê");
        check("tiền nhà 3 triệu", 3_000_000, "tiền nhà");
        check("Tiền điện 500 ngàn đồng", 500_000, "Tiền điện");
    }

    @Test
    public void partsAddUp() {
        check("mua giày 2 triệu 500 nghìn", 2_500_000, "mua giày");
        check("2 triệu rưỡi tiền học", 2_500_000, "tiền học");
    }

    @Test
    public void separatorsAndDecimals() {
        check("1,5 triệu sửa xe", 1_500_000, "sửa xe");
        check("lương 20.000.000 đồng", 20_000_000, "lương");
        check("đổ xăng 80.000", 80_000, "đổ xăng");
        check("ăn trưa 50.000đ", 50_000, "ăn trưa");
        check("ăn trưa 50000", 50_000, "ăn trưa");
        check("ăn trưa 50.000 ₫", 50_000, "ăn trưa");
        check("ăn trưa 50,000đ", 50_000, "ăn trưa");
    }

    @Test
    public void englishUnits() {
        check("lunch 50 thousand", 50_000, "lunch");
        check("rent 3 million dong", 3_000_000, "rent");
        check("coffee 35,000", 35_000, "coffee");
    }

    @Test
    public void countsStayInTheNote() {
        check("mua 2 ly cà phê 60 nghìn", 60_000, "mua 2 ly cà phê");
    }

    @Test
    public void noAmountKeepsTheWholeSentence() {
        check(" đi chợ ", 0, "đi chợ");
    }
}

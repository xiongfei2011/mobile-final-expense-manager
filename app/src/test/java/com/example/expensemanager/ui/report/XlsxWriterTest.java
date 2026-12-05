package com.example.expensemanager.ui.report;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public class XlsxWriterTest {
    @Test
    public void writesTheFivePartsWithTextAndNumbers() throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        XlsxWriter.write(out, Arrays.asList(
                Arrays.asList("Ngày", "Số tiền"),
                Arrays.asList("=1+1 <b> & \"x\"\u0001", 120_000L)));

        Map<String, String> parts = new HashMap<>();
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(out.toByteArray()))) {
            for (ZipEntry entry; (entry = zip.getNextEntry()) != null; ) {
                parts.put(entry.getName(), new String(readAll(zip), StandardCharsets.UTF_8));
            }
        }
        List<String> names = new ArrayList<>(parts.keySet());
        Collections.sort(names);
        assertEquals(Arrays.asList("[Content_Types].xml", "_rels/.rels", "xl/_rels/workbook.xml.rels",
                "xl/workbook.xml", "xl/worksheets/sheet1.xml"), names);
        String sheet = parts.get("xl/worksheets/sheet1.xml");
        assertTrue(sheet.contains("<t xml:space=\"preserve\">Ngày</t>"));
        // A formula-looking note stays text; markup is escaped; control characters are dropped.
        assertTrue(sheet.contains("<t xml:space=\"preserve\">=1+1 &lt;b&gt; &amp; &quot;x&quot;</t>"));
        assertTrue(sheet.contains("<c><v>120000</v></c>"));
    }

    private static byte[] readAll(ZipInputStream zip) throws Exception {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        byte[] buffer = new byte[4096];
        for (int n; (n = zip.read(buffer)) > 0; ) {
            bytes.write(buffer, 0, n);
        }
        return bytes.toByteArray();
    }
}

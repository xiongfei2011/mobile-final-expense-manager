package com.example.expensemanager.ui.report;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * The smallest .xlsx Excel opens: one sheet of text and number cells, zipped with the JDK, so the
 * app needs no spreadsheet library. Text is stored as text, never as a formula.
 */
final class XlsxWriter {
    static final String MIME = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
    private static final String XML = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>";
    private static final String RELS = "http://schemas.openxmlformats.org/package/2006/relationships";
    private static final String DOC_RELS = "http://schemas.openxmlformats.org/officeDocument/2006/relationships";
    private static final String MAIN = "http://schemas.openxmlformats.org/spreadsheetml/2006/main";
    private static final String TYPE = "application/vnd.openxmlformats-officedocument.spreadsheetml.";

    private XlsxWriter() {
    }

    /** Writes {@code rows} (Strings and Numbers) to {@code out}; the caller closes the stream. */
    static void write(OutputStream out, List<List<Object>> rows) throws IOException {
        ZipOutputStream zip = new ZipOutputStream(out);
        entry(zip, "[Content_Types].xml", XML
                + "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">"
                + "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>"
                + "<Default Extension=\"xml\" ContentType=\"application/xml\"/>"
                + "<Override PartName=\"/xl/workbook.xml\" ContentType=\"" + TYPE + "sheet.main+xml\"/>"
                + "<Override PartName=\"/xl/worksheets/sheet1.xml\" ContentType=\"" + TYPE + "worksheet+xml\"/>"
                + "</Types>");
        entry(zip, "_rels/.rels", XML + "<Relationships xmlns=\"" + RELS + "\">"
                + "<Relationship Id=\"rId1\" Type=\"" + DOC_RELS + "/officeDocument\" Target=\"xl/workbook.xml\"/>"
                + "</Relationships>");
        entry(zip, "xl/workbook.xml", XML + "<workbook xmlns=\"" + MAIN + "\" xmlns:r=\"" + DOC_RELS + "\">"
                + "<sheets><sheet name=\"Sheet1\" sheetId=\"1\" r:id=\"rId1\"/></sheets></workbook>");
        entry(zip, "xl/_rels/workbook.xml.rels", XML + "<Relationships xmlns=\"" + RELS + "\">"
                + "<Relationship Id=\"rId1\" Type=\"" + DOC_RELS + "/worksheet\" Target=\"worksheets/sheet1.xml\"/>"
                + "</Relationships>");
        int columns = rows.isEmpty() ? 1 : rows.get(0).size();
        StringBuilder sheet = new StringBuilder(XML).append("<worksheet xmlns=\"").append(MAIN).append("\">")
                .append("<cols><col min=\"1\" max=\"").append(columns)
                .append("\" width=\"18\" customWidth=\"1\"/></cols><sheetData>");
        for (List<Object> row : rows) {
            sheet.append("<row>");
            for (Object cell : row) {
                if (cell instanceof Number) {
                    sheet.append("<c><v>").append(cell).append("</v></c>");
                } else {
                    sheet.append("<c t=\"inlineStr\"><is><t xml:space=\"preserve\">")
                            .append(escape(String.valueOf(cell))).append("</t></is></c>");
                }
            }
            sheet.append("</row>");
        }
        entry(zip, "xl/worksheets/sheet1.xml", sheet.append("</sheetData></worksheet>").toString());
        zip.finish();
    }

    /** XML-escapes and drops the control characters XML cannot hold at all. */
    static String escape(String text) {
        StringBuilder out = new StringBuilder(text.length());
        for (char c : text.toCharArray()) {
            switch (c) {
                case '&': out.append("&amp;"); break;
                case '<': out.append("&lt;"); break;
                case '>': out.append("&gt;"); break;
                case '"': out.append("&quot;"); break;
                default:
                    if (c >= 0x20 || c == '\t' || c == '\n' || c == '\r') {
                        out.append(c);
                    }
            }
        }
        return out.toString();
    }

    private static void entry(ZipOutputStream zip, String name, String content) throws IOException {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(content.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }
}

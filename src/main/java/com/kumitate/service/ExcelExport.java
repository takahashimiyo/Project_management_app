package com.kumitate.service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import org.apache.poi.ss.SpreadsheetVersion;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.*;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.util.HtmlUtils;

/** XLSX generation. User input is always written as text, never as formulas or links. */
public final class ExcelExport {
    private static final String[] PROJECT_HEADERS = {"案件名", "クライアント名", "担当者", "開始日", "納期", "状態", "進捗率"};
    private static final String[] TASK_HEADERS = {"タスク名", "プロジェクト", "担当者", "開始日", "納期", "状態", "優先度"};
    private static final DateTimeFormatter FILE_DATE = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");
    private static final ZoneId TOKYO = ZoneId.of("Asia/Tokyo");
    private ExcelExport() {}

    public static byte[] projects(List<ExportData.ProjectRow> rows) { return projects(rows, LocalDate.now(TOKYO)); }
    static byte[] projects(List<ExportData.ProjectRow> rows, LocalDate today) {
        return create("プロジェクト一覧", PROJECT_HEADERS, rows.size(), true, today, (sheet, styles) -> {
            for (int i = 0; i < rows.size(); i++) {
                var item = rows.get(i); Row row = sheet.createRow(i + 1); row.setHeightInPoints(20);
                int stripe = i % 2;
                text(row, 0, item.name(), styles.text[stripe]); text(row, 1, item.client(), styles.text[stripe]);
                text(row, 2, item.manager(), styles.text[stripe]); date(row, 3, item.start(), styles.date[stripe]);
                due(sheet, row, item.due(), item.status(), today, styles, stripe);
                text(row, 5, item.status(), styles.status(item.status(), stripe));
                Cell cell = row.createCell(6, CellType.NUMERIC); cell.setCellValue(item.progress() / 100.0); cell.setCellStyle(styles.percent[stripe]);
            }
        });
    }
    public static byte[] tasks(List<ExportData.TaskRow> rows) { return tasks(rows, LocalDate.now(TOKYO)); }
    static byte[] tasks(List<ExportData.TaskRow> rows, LocalDate today) {
        return create("タスク一覧", TASK_HEADERS, rows.size(), false, today, (sheet, styles) -> {
            for (int i = 0; i < rows.size(); i++) {
                var item = rows.get(i); Row row = sheet.createRow(i + 1); row.setHeightInPoints(20);
                int stripe = i % 2;
                text(row, 0, item.name(), styles.text[stripe]); text(row, 1, item.project(), styles.text[stripe]);
                text(row, 2, item.assignee(), styles.text[stripe]); date(row, 3, item.start(), styles.date[stripe]);
                due(sheet, row, item.due(), item.status(), today, styles, stripe);
                text(row, 5, item.status(), styles.status(item.status(), stripe));
                text(row, 6, item.priority(), styles.priority(item.priority(), stripe));
            }
        });
    }
    @FunctionalInterface private interface RowsWriter { void write(XSSFSheet sheet, Styles styles); }
    static void validateRowCount(int count) {
        if (count < 0 || count > SpreadsheetVersion.EXCEL2007.getMaxRows() - 1) throw new IllegalStateException("Excel row limit exceeded");
    }
    private static byte[] create(String name, String[] headers, int count, boolean project, LocalDate today, RowsWriter writer) {
        validateRowCount(count);
        try (var workbook = new XSSFWorkbook(); var output = new ByteArrayOutputStream()) {
            var sheet = workbook.createSheet(name); var styles = new Styles(workbook);
            int[] widths = {32, 30, 18, 14, 14, 14, 14};
            for (int i = 0; i < widths.length; i++) sheet.setColumnWidth(i, widths[i] * 256);
            sheet.createFreezePane(0, 1);
            sheet.setAutoFilter(new CellRangeAddress(0, count, 0, 6));
            var header = sheet.createRow(0); header.setHeightInPoints(26);
            for (int i = 0; i < headers.length; i++) text(header, i, headers[i], styles.header);
            comment(sheet, header.getCell(4), "出力基準日: " + today + "\n未完了のみ: 昨日以前は納期超過、当日は本日納期、明日〜7日後は納期接近。色は出力時点の状態です。");
            writer.write(sheet, styles);
            if (project && count > 0) {
                var formatting = sheet.getSheetConditionalFormatting();
                var rule = formatting.createConditionalFormattingRule(color("ABD2DC"));
                var bar = rule.getDataBarFormatting(); bar.setIconOnly(false);
                bar.getMinThreshold().setRangeType(ConditionalFormattingThreshold.RangeType.NUMBER); bar.getMinThreshold().setValue(0d);
                bar.getMaxThreshold().setRangeType(ConditionalFormattingThreshold.RangeType.NUMBER); bar.getMaxThreshold().setValue(1d);
                formatting.addConditionalFormatting(new CellRangeAddress[]{new CellRangeAddress(1, count, 6, 6)}, rule);
            }
            var print = sheet.getPrintSetup(); print.setPaperSize(PrintSetup.A4_PAPERSIZE); print.setLandscape(true);
            sheet.setFitToPage(true); print.setFitWidth((short)1); print.setFitHeight((short)0);
            sheet.setRepeatingRows(CellRangeAddress.valueOf("1:1"));
            workbook.setPrintArea(workbook.getSheetIndex(sheet), 0, 6, 0, count);
            sheet.setMargin(Sheet.LeftMargin, 0.3); sheet.setMargin(Sheet.RightMargin, 0.3);
            sheet.setMargin(Sheet.TopMargin, 0.5); sheet.setMargin(Sheet.BottomMargin, 0.5);
            sheet.getFooter().setRight("&P / &N");
            workbook.write(output); return output.toByteArray();
        } catch (IOException ex) { throw new IllegalStateException("Excel generation failed", ex); }
    }
    private static void text(Row row, int column, String value, CellStyle style) {
        String text = value == null ? "" : value;
        if (text.length() > SpreadsheetVersion.EXCEL2007.getMaxTextLength()) throw new IllegalStateException("Excel cell text limit exceeded");
        var cell = row.createCell(column, CellType.STRING); cell.setCellValue(text); cell.setCellStyle(style);
    }
    private static void date(Row row, int column, LocalDate value, CellStyle style) {
        if (value == null) { text(row, column, "", style); return; }
        if (value.isBefore(LocalDate.of(1900, 1, 1)) || value.isAfter(LocalDate.of(9999, 12, 31))) throw new IllegalStateException("Excel date out of range");
        Cell cell = row.createCell(column, CellType.NUMERIC); cell.setCellValue(value); cell.setCellStyle(style);
    }
    private static void due(XSSFSheet sheet, Row row, LocalDate value, String status, LocalDate today, Styles styles, int stripe) {
        String label = null;
        if (value != null && !"完了".equals(status)) {
            if (value.isBefore(today)) label = "納期超過";
            else if (value.equals(today)) label = "本日納期";
            else if (!value.isAfter(today.plusDays(7))) label = "納期接近";
        }
        CellStyle style = label == null ? styles.date[stripe] : label.equals("納期超過") ? styles.overdue : styles.warning;
        date(row, 4, value, style);
        if (label != null) comment(sheet, row.getCell(4), label + "\n出力基準日: " + today + "\n出力時点の状態です。");
    }
    private static void comment(XSSFSheet sheet, Cell cell, String value) {
        var helper = sheet.getWorkbook().getCreationHelper(); var anchor = helper.createClientAnchor();
        anchor.setCol1(cell.getColumnIndex()); anchor.setCol2(Math.min(cell.getColumnIndex() + 4, 16383));
        anchor.setRow1(cell.getRowIndex()); anchor.setRow2(cell.getRowIndex() + 4);
        var note = sheet.createDrawingPatriarch().createCellComment(anchor);
        note.setAuthor("Kumitate"); note.setString(helper.createRichTextString(value)); cell.setCellComment(note);
    }
    private static XSSFColor color(String hex) { return new XSSFColor(new byte[]{(byte)Integer.parseInt(hex.substring(0,2),16), (byte)Integer.parseInt(hex.substring(2,4),16), (byte)Integer.parseInt(hex.substring(4,6),16)}, null); }
    private static final class Styles {
        final XSSFWorkbook workbook; final XSSFCellStyle header, overdue, warning;
        final XSSFCellStyle[] text = new XSSFCellStyle[2], date = new XSSFCellStyle[2], percent = new XSSFCellStyle[2], center = new XSSFCellStyle[2];
        final XSSFCellStyle pending, progress, complete, high, medium, low;
        Styles(XSSFWorkbook wb) {
            workbook = wb;
            header = style("367D91", "FFFFFF", true, HorizontalAlignment.CENTER, null);
            for (int i=0; i<2; i++) {
                String bg = i == 0 ? "FFFFFF" : "F1F7F7";
                text[i]=style(bg,"233C44",false,HorizontalAlignment.LEFT,null);
                center[i]=style(bg,"233C44",false,HorizontalAlignment.CENTER,null);
                date[i]=style(bg,"233C44",false,HorizontalAlignment.CENTER,"yyyy/mm/dd");
                percent[i]=style(bg,"233C44",false,HorizontalAlignment.RIGHT,"0%");
            }
            pending=style("E9EAEC","536367",false,HorizontalAlignment.CENTER,null);
            progress=style("DCECF5","285F6E",false,HorizontalAlignment.CENTER,null);
            complete=style("DCEEE3","30664F",false,HorizontalAlignment.CENTER,null);
            high=style("FBE3E1","B94E48",true,HorizontalAlignment.CENTER,null);
            medium=style("FFF0D7","94691F",false,HorizontalAlignment.CENTER,null);
            low=style("E2EFF0","285F6E",false,HorizontalAlignment.CENTER,null);
            overdue=style("FBE3E1","B94E48",false,HorizontalAlignment.CENTER,"yyyy/mm/dd");
            warning=style("FFF0D7","94691F",false,HorizontalAlignment.CENTER,"yyyy/mm/dd");
        }
        XSSFCellStyle status(String value, int stripe) { return switch (value) { case "未着手" -> pending; case "進行中" -> progress; case "完了" -> complete; default -> center[stripe]; }; }
        XSSFCellStyle priority(String value, int stripe) { return switch (value) { case "高" -> high; case "中" -> medium; case "低" -> low; default -> center[stripe]; }; }
        XSSFCellStyle style(String bg, String fg, boolean bold, HorizontalAlignment alignment, String format) {
            var font=workbook.createFont(); font.setFontName("Noto Sans JP"); font.setFontHeightInPoints((short)11); font.setBold(bold); font.setColor(color(fg));
            var s=workbook.createCellStyle(); s.setFont(font); s.setFillForegroundColor(color(bg)); s.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            s.setAlignment(alignment); s.setVerticalAlignment(VerticalAlignment.CENTER); s.setWrapText(false); s.setShrinkToFit(false);
            s.setBorderTop(BorderStyle.THIN); s.setBorderBottom(BorderStyle.THIN); s.setBorderLeft(BorderStyle.THIN); s.setBorderRight(BorderStyle.THIN);
            var border=color("DCE6E7"); s.setTopBorderColor(border); s.setBottomBorderColor(border); s.setLeftBorderColor(border); s.setRightBorderColor(border);
            if (format != null) s.setDataFormat(workbook.createDataFormat().getFormat(format)); return s;
        }
    }
    public static ResponseEntity<byte[]> response(String target, byte[] bytes) {
        String filename = "kumitate_" + target + "_" + FILE_DATE.format(ZonedDateTime.now(TOKYO)) + ".xlsx";
        return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(filename).build().toString())
            .header(HttpHeaders.CACHE_CONTROL, "no-store").contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")).body(bytes);
    }
    public static ResponseEntity<byte[]> error(boolean invalid, String contextPath, String target) {
        String message = invalid ? "絞り込み条件を確認してください。" : "出力できませんでした。時間をおいて再度お試しください。";
        String back = HtmlUtils.htmlEscape(contextPath + "/" + target);
        String html = "<!DOCTYPE html><html lang=\"ja\"><meta charset=\"UTF-8\"><title>Excel出力エラー</title><body><h1>Excel出力エラー</h1><p>" + message + "</p><p><a href=\"" + back + "\">一覧へ戻る</a></p></body></html>";
        return ResponseEntity.status(invalid ? 400 : 500).header(HttpHeaders.CACHE_CONTROL, "no-store").contentType(new MediaType("text", "html", StandardCharsets.UTF_8)).body(html.getBytes(StandardCharsets.UTF_8));
    }
}

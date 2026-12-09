package com.kumitate.service;

import java.io.ByteArrayInputStream;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.apache.poi.ss.SpreadsheetVersion;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ExcelDesignTest {
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 8);
    private XSSFWorkbook projects(List<ExportData.ProjectRow> rows) throws Exception {
        return new XSSFWorkbook(new ByteArrayInputStream(ExcelExport.projects(rows, TODAY)));
    }
    private ExportData.ProjectRow project(String name, LocalDate due, String status, long progress) {
        return new ExportData.ProjectRow(name, "顧客", "担当", TODAY.minusDays(10), due, status, progress);
    }
    private static String rgb(XSSFColor color) { String value=color.getARGBHex(); return value.substring(value.length()-6); }
    private static String fill(Cell cell) { return rgb(((XSSFCellStyle)cell.getCellStyle()).getFillForegroundXSSFColor()); }
    private static String font(Cell cell) { return rgb(((XSSFFont)cell.getSheet().getWorkbook().getFontAt(cell.getCellStyle().getFontIndex())).getXSSFColor()); }
    @Test void workbookFormattingBarAndPrintSettingsRoundTrip() throws Exception {
        String longText = "長い名称".repeat(30) + "\n=改行を保持";
        try (var wb = projects(List.of(project(longText, TODAY.plusDays(8), "未着手", 0), project("B",TODAY.plusDays(9),"進行中",33), project("C",TODAY.plusDays(9),"完了",100)))) {
            var sheet = wb.getSheetAt(0); var header = sheet.getRow(0); var first = sheet.getRow(1); var second = sheet.getRow(2);
            assertEquals(26, header.getHeightInPoints()); assertEquals(20, first.getHeightInPoints());
            assertEquals("367D91", fill(header.getCell(0))); assertEquals("FFFFFF", font(header.getCell(0)));
            var headerFont = wb.getFontAt(header.getCell(0).getCellStyle().getFontIndex());
            assertEquals("Noto Sans JP", headerFont.getFontName()); assertEquals(11, headerFont.getFontHeightInPoints()); assertTrue(headerFont.getBold());
            assertEquals("FFFFFF", fill(first.getCell(0))); assertEquals("F1F7F7", fill(second.getCell(0)));
            assertEquals("DCE6E7", rgb(((XSSFCellStyle)first.getCell(0).getCellStyle()).getBottomBorderXSSFColor()));
            assertEquals(longText, first.getCell(0).getStringCellValue());
            for (var row : sheet) for (var cell : row) { assertFalse(cell.getCellStyle().getWrapText()); assertFalse(cell.getCellStyle().getShrinkToFit()); }
            assertEquals(HorizontalAlignment.LEFT, first.getCell(0).getCellStyle().getAlignment());
            assertEquals(HorizontalAlignment.CENTER, first.getCell(3).getCellStyle().getAlignment());
            assertEquals(HorizontalAlignment.CENTER, first.getCell(5).getCellStyle().getAlignment());
            assertEquals(HorizontalAlignment.RIGHT, first.getCell(6).getCellStyle().getAlignment());
            int[] widths = {32,30,18,14,14,14,14}; for (int i=0;i<7;i++) assertEquals(widths[i]*256,sheet.getColumnWidth(i));
            assertEquals(1, sheet.getPaneInformation().getHorizontalSplitPosition());
            assertEquals("A1:G4",sheet.getCTWorksheet().getAutoFilter().getRef());
            var cf=sheet.getSheetConditionalFormatting(); assertEquals(1,cf.getNumConditionalFormattings());
            assertEquals("G2:G4",cf.getConditionalFormattingAt(0).getFormattingRanges()[0].formatAsString());
            var bar=cf.getConditionalFormattingAt(0).getRule(0).getDataBarFormatting();
            assertNotNull(bar); assertFalse(bar.isIconOnly());
            assertEquals(ConditionalFormattingThreshold.RangeType.NUMBER,bar.getMinThreshold().getRangeType()); assertEquals(0d,bar.getMinThreshold().getValue());
            assertEquals(ConditionalFormattingThreshold.RangeType.NUMBER,bar.getMaxThreshold().getRangeType()); assertEquals(1d,bar.getMaxThreshold().getValue());
            assertEquals("ABD2DC", rgb((XSSFColor)bar.getColor()));
            var formatter=new DataFormatter(); assertEquals("0%",formatter.formatCellValue(first.getCell(6))); assertEquals("33%",formatter.formatCellValue(second.getCell(6))); assertEquals("100%",formatter.formatCellValue(sheet.getRow(3).getCell(6)));
            assertTrue(sheet.getPrintSetup().getLandscape()); assertEquals(PrintSetup.A4_PAPERSIZE,sheet.getPrintSetup().getPaperSize());
            assertEquals(1,sheet.getPrintSetup().getFitWidth()); assertEquals(0,sheet.getPrintSetup().getFitHeight());
            assertEquals("1:1",sheet.getRepeatingRows().formatAsString()); assertTrue(wb.getPrintArea(0).contains("$A$1:$G$4"));
            assertNotNull(header.getCell(4).getCellComment()); assertTrue(header.getCell(4).getCellComment().getString().getString().contains("2026-12-08"));
            assertEquals("E9EAEC",fill(first.getCell(5))); assertEquals("DCECF5",fill(second.getCell(5))); assertEquals("DCEEE3",fill(sheet.getRow(3).getCell(5)));
            assertTrue(wb.getNumCellStyles() < 30);
        }
    }
    @Test void dueDateBoundariesAndPriorityForBothSheets() throws Exception {
        LocalDate[] dates = {TODAY.minusDays(1), TODAY, TODAY.plusDays(1), TODAY.plusDays(7), TODAY.plusDays(8), TODAY.minusDays(1)};
        String[] expected = {"FBE3E1","FFF0D7","FFF0D7","FFF0D7","FFFFFF","F1F7F7"};
        String[] labels = {"納期超過","本日納期","納期接近","納期接近",null,null};
        var projects = new ArrayList<ExportData.ProjectRow>(); var tasks = new ArrayList<ExportData.TaskRow>();
        for(int i=0;i<dates.length;i++) {
            String status = i==5 ? "完了" : "進行中";
            projects.add(project("P"+i,dates[i],status,33));
            tasks.add(new ExportData.TaskRow("T"+i,"P","担当",TODAY.minusDays(10),dates[i],status,new String[]{"高","中","低"}[i%3]));
        }
        try (var p=projects(projects); var t=new XSSFWorkbook(new ByteArrayInputStream(ExcelExport.tasks(tasks,TODAY)))) {
            for(var wb : List.of(p,t)) for(int i=0;i<dates.length;i++) {
                var cell=wb.getSheetAt(0).getRow(i+1).getCell(4); assertEquals(expected[i],fill(cell));
                assertEquals(CellType.NUMERIC,cell.getCellType()); assertEquals("yyyy/mm/dd",cell.getCellStyle().getDataFormatString());
                assertEquals(dates[i],cell.getLocalDateTimeCellValue().toLocalDate());
                if(labels[i]==null) assertNull(cell.getCellComment());
                else { assertTrue(cell.getCellComment().getString().getString().contains(labels[i])); assertTrue(cell.getCellComment().getString().getString().contains("2026-12-08")); }
            }
            var sheet=t.getSheetAt(0); assertEquals("FBE3E1",fill(sheet.getRow(1).getCell(6))); assertEquals("B94E48",font(sheet.getRow(1).getCell(6)));
            assertTrue(t.getFontAt(sheet.getRow(1).getCell(6).getCellStyle().getFontIndex()).getBold());
            assertEquals("FFF0D7",fill(sheet.getRow(2).getCell(6))); assertEquals("E2EFF0",fill(sheet.getRow(3).getCell(6)));
            assertEquals(0,sheet.getSheetConditionalFormatting().getNumConditionalFormattings());
        }
    }
    @Test void emptyAndRowLimit() throws Exception {
        try(var wb=projects(List.of())) {
            var sheet=wb.getSheetAt(0); assertEquals("A1:G1",sheet.getCTWorksheet().getAutoFilter().getRef());
            assertEquals(0,sheet.getSheetConditionalFormatting().getNumConditionalFormattings()); assertTrue(wb.getPrintArea(0).contains("$A$1:$G$1"));
            assertNotNull(sheet.getRow(0).getCell(4).getCellComment());
        }
        assertDoesNotThrow(() -> ExcelExport.validateRowCount(SpreadsheetVersion.EXCEL2007.getMaxRows()-1));
        assertThrows(IllegalStateException.class, () -> ExcelExport.validateRowCount(SpreadsheetVersion.EXCEL2007.getMaxRows()));
    }
}

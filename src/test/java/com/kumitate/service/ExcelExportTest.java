package com.kumitate.service;

import java.io.ByteArrayInputStream;
import java.time.LocalDate;
import java.util.List;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ExcelExportTest {
    @Test void projectCellsPreserveTextAndTypes() throws Exception {
        String dangerous = "  =SUM(1,2)\n\"😀\"";
        var data = new ExportData.ProjectRow(dangerous, null, "+担当", LocalDate.of(2026, 1, 2), LocalDate.of(2026, 2, 3), "進行中", 33);
        try (var wb = new XSSFWorkbook(new ByteArrayInputStream(ExcelExport.projects(List.of(data))))) {
            var sheet = wb.getSheet("プロジェクト一覧"); assertNotNull(sheet);
            String[] headers = {"案件名", "クライアント名", "担当者", "開始日", "納期", "状態", "進捗率"};
            for (int i = 0; i < 7; i++) assertEquals(headers[i], sheet.getRow(0).getCell(i).getStringCellValue());
            var row = sheet.getRow(1); assertEquals(dangerous, row.getCell(0).getStringCellValue());
            assertEquals("", row.getCell(1).getStringCellValue()); assertEquals("+担当", row.getCell(2).getStringCellValue());
            assertEquals(CellType.NUMERIC, row.getCell(3).getCellType()); assertEquals(LocalDate.of(2026,1,2), row.getCell(3).getLocalDateTimeCellValue().toLocalDate());
            assertEquals("yyyy/mm/dd", row.getCell(3).getCellStyle().getDataFormatString());
            assertEquals(CellType.NUMERIC, row.getCell(6).getCellType()); assertEquals(0.33, row.getCell(6).getNumericCellValue(), 0.000001);
            assertEquals("0%", row.getCell(6).getCellStyle().getDataFormatString());
            for (var r : sheet) for (var cell : r) { assertNotEquals(CellType.FORMULA, cell.getCellType()); assertNull(cell.getHyperlink()); }
        }
    }
    @Test void taskHeaderAndEmptyFiles() throws Exception {
        try (var wb = new XSSFWorkbook(new ByteArrayInputStream(ExcelExport.tasks(List.of())))) {
            var sheet = wb.getSheet("タスク一覧"); assertEquals(1, sheet.getPhysicalNumberOfRows());
            String[] headers = {"タスク名", "プロジェクト", "担当者", "開始日", "納期", "状態", "優先度"};
            for (int i = 0; i < 7; i++) assertEquals(headers[i], sheet.getRow(0).getCell(i).getStringCellValue());
        }
    }
    @Test void rejectsOverlongTextWithoutTruncation() {
        var item = new ExportData.TaskRow("a".repeat(32768), "案件", "担当", LocalDate.of(2026,1,1), LocalDate.of(2026,1,2), "未着手", "中");
        assertThrows(IllegalStateException.class, () -> ExcelExport.tasks(List.of(item)));
    }
}

package com.kumitate.service;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CsvExportTest {
    @Test void dangerousPrefixesAreProtectedAndOrdinaryNamesRemainUnchanged() {
        for (String value : List.of("=1+2", "+1", "-1", "@x", "＝1", "＋1", "－1", "＠x", " =1", "　+1", "\tname", "\rname", "\nname", "\u200b=x"))
            assertEquals("\t" + value, CsvExport.safe(value), value);
        for (String value : List.of("通常の名前", " 会社", "😀", "a,=1", "a\"\r\n=1")) assertEquals(value, CsvExport.safe(value));
        assertEquals("", CsvExport.safe(null));
    }
    @Test void quotesBOMCrLfAndValuesAreEncoded() {
        var row = new ExportData.ProjectRow("=x,\"😀\"\nnext", null, "担当", LocalDate.of(2026, 1, 2), LocalDate.of(2026, 2, 3), "進行中", 33);
        byte[] bytes = CsvExport.projects(List.of(row));
        assertArrayEquals(new byte[] {(byte)0xef,(byte)0xbb,(byte)0xbf}, java.util.Arrays.copyOf(bytes, 3));
        String csv = new String(bytes, StandardCharsets.UTF_8);
        assertEquals("\ufeff\"案件名\",\"クライアント名\",\"担当者\",\"開始日\",\"納期\",\"状態\",\"進捗率\"\r\n\"\t=x,\"\"😀\"\"\nnext\",\"\",\"担当\",\"2026/01/02\",\"2026/02/03\",\"進行中\",\"33%\"\r\n", csv);
    }
    @Test void zeroRowsHaveOnlyHeaderAndTaskFieldsAreOrdered() {
        assertEquals("\ufeff\"タスク名\",\"プロジェクト\",\"担当者\",\"開始日\",\"納期\",\"状態\",\"優先度\"\r\n", new String(CsvExport.tasks(List.of()), StandardCharsets.UTF_8));
        var row = new ExportData.TaskRow("タスク", "案件", "氏名", LocalDate.of(2026,1,1), LocalDate.of(2026,1,2), "未着手", "中");
        assertTrue(new String(CsvExport.tasks(List.of(row)), StandardCharsets.UTF_8).endsWith("\"タスク\",\"案件\",\"氏名\",\"2026/01/01\",\"2026/01/02\",\"未着手\",\"中\"\r\n"));
    }
}

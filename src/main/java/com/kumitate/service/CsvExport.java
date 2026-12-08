package com.kumitate.service;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

/** CSV-only encoding and spreadsheet mitigation; source data is never modified. */
public final class CsvExport {
    private CsvExport() {}
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyy/MM/dd");
    private static final DateTimeFormatter FILE_DATE = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");
    public static byte[] projects(List<ExportData.ProjectRow> rows) {
        StringBuilder csv = new StringBuilder("\ufeff");
        row(csv, "案件名", "クライアント名", "担当者", "開始日", "納期", "状態", "進捗率");
        for (var r : rows) row(csv, safe(r.name()), safe(r.client()), safe(r.manager()), date(r.start()), date(r.due()), r.status(), r.progress() + "%");
        return csv.toString().getBytes(StandardCharsets.UTF_8);
    }
    public static byte[] tasks(List<ExportData.TaskRow> rows) {
        StringBuilder csv = new StringBuilder("\ufeff");
        row(csv, "タスク名", "プロジェクト", "担当者", "開始日", "納期", "状態", "優先度");
        for (var r : rows) row(csv, safe(r.name()), safe(r.project()), safe(r.assignee()), date(r.start()), date(r.due()), r.status(), r.priority());
        return csv.toString().getBytes(StandardCharsets.UTF_8);
    }
    private static String date(LocalDate date) { return date == null ? "" : DATE.format(date); }
    static String safe(String value) {
        if (value == null || value.isEmpty()) return "";
        for (int i = 0; i < value.length();) {
            int c = value.codePointAt(i);
            if (c == '=' || c == '+' || c == '-' || c == '@' || c == '＝' || c == '＋' || c == '－' || c == '＠' || Character.isISOControl(c) || Character.getType(c) == Character.FORMAT) return "\t" + value;
            if (!Character.isWhitespace(c) && !Character.isSpaceChar(c)) break;
            i += Character.charCount(c);
        }
        return value;
    }
    private static void row(StringBuilder out, String... fields) {
        for (int i = 0; i < fields.length; i++) {
            if (i > 0) out.append(',');
            out.append('"').append((fields[i] == null ? "" : fields[i]).replace("\"", "\"\"")).append('"');
        }
        out.append("\r\n");
    }
    public static ResponseEntity<byte[]> response(String target, byte[] bytes) {
        String filename = "kumitate_" + target + "_" + FILE_DATE.format(ZonedDateTime.now(ZoneId.of("Asia/Tokyo"))) + ".csv";
        return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(filename).build().toString())
            .header(HttpHeaders.CACHE_CONTROL, "no-store").contentType(new MediaType("text", "csv", StandardCharsets.UTF_8)).body(bytes);
    }
    public static ResponseEntity<byte[]> error(boolean invalid, String contextPath, String target) {
        String message = invalid ? "絞り込み条件を確認してください。" : "出力できませんでした。時間をおいて再度お試しください。";
        String back = org.springframework.web.util.HtmlUtils.htmlEscape(contextPath + "/" + target);
        String html = "<!DOCTYPE html><html lang=\"ja\"><meta charset=\"UTF-8\"><title>CSV出力エラー</title><body><h1>CSV出力エラー</h1><p>" + message + "</p><p><a href=\"" + back + "\">一覧へ戻る</a></p></body></html>";
        return ResponseEntity.status(invalid ? 400 : 500).header(HttpHeaders.CACHE_CONTROL, "no-store")
            .contentType(new MediaType("text", "html", StandardCharsets.UTF_8)).body(html.getBytes(StandardCharsets.UTF_8));
    }
}

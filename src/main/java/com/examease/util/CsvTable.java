package com.examease.util;

import com.examease.exception.InvalidInputException;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class CsvTable {
    public record Table(List<String> headers, List<Map<String, String>> rows) {
    }

    private CsvTable() {
    }

    public static List<Map<String, String>> parse(String csv) {
        return parseTable(csv).rows();
    }

    public static Table parseTable(String csv) {
        if (csv == null || csv.isBlank()) {
            throw new InvalidInputException("CSV file is empty.");
        }

        List<List<String>> records = parseRecords(csv);
        if (records.isEmpty()) {
            throw new InvalidInputException("CSV file is empty.");
        }

        List<String> headers = records.get(0).stream()
                .map(value -> value.replace("\uFEFF", "").trim().toLowerCase(Locale.ROOT))
                .toList();
        if (headers.stream().anyMatch(String::isEmpty)
                || headers.stream().distinct().count() != headers.size()) {
            throw new InvalidInputException("CSV headers must be non-empty and unique.");
        }

        List<Map<String, String>> rows = new ArrayList<>();
        for (int rowIndex = 1; rowIndex < records.size(); rowIndex++) {
            List<String> values = records.get(rowIndex);
            if (values.size() == 1 && values.get(0).isBlank()) {
                continue;
            }
            if (values.size() != headers.size()) {
                throw new InvalidInputException(
                        "CSV row " + (rowIndex + 1) + " has " + values.size()
                                + " fields; expected " + headers.size() + ".");
            }

            Map<String, String> row = new LinkedHashMap<>();
            for (int column = 0; column < headers.size(); column++) {
                row.put(headers.get(column), values.get(column).trim());
            }
            rows.add(row);
        }
        return new Table(List.copyOf(headers), List.copyOf(rows));
    }

    public static String write(List<String> headers, List<List<String>> rows) {
        StringBuilder csv = new StringBuilder();
        appendRecord(csv, headers);
        for (List<String> row : rows) {
            appendRecord(csv, row);
        }
        return csv.toString();
    }

    private static List<List<String>> parseRecords(String csv) {
        List<List<String>> records = new ArrayList<>();
        List<String> record = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        boolean quoted = false;

        for (int index = 0; index < csv.length(); index++) {
            char current = csv.charAt(index);
            if (quoted) {
                if (current == '"') {
                    if (index + 1 < csv.length() && csv.charAt(index + 1) == '"') {
                        field.append('"');
                        index++;
                    } else {
                        quoted = false;
                    }
                } else {
                    field.append(current);
                }
            } else if (current == '"' && field.isEmpty()) {
                quoted = true;
            } else if (current == ',') {
                record.add(field.toString());
                field.setLength(0);
            } else if (current == '\n' || current == '\r') {
                record.add(field.toString());
                field.setLength(0);
                if (!(record.size() == 1 && record.get(0).isBlank())) {
                    records.add(record);
                }
                record = new ArrayList<>();
                if (current == '\r' && index + 1 < csv.length() && csv.charAt(index + 1) == '\n') {
                    index++;
                }
            } else {
                field.append(current);
            }
        }

        if (quoted) {
            throw new InvalidInputException("CSV contains an unclosed quoted field.");
        }
        if (!record.isEmpty() || field.length() > 0) {
            record.add(field.toString());
            records.add(record);
        }
        return records;
    }

    private static void appendRecord(StringBuilder csv, List<String> values) {
        for (int index = 0; index < values.size(); index++) {
            if (index > 0) {
                csv.append(',');
            }
            String value = values.get(index) == null ? "" : values.get(index);
            csv.append('"').append(value.replace("\"", "\"\"")).append('"');
        }
        csv.append('\n');
    }
}

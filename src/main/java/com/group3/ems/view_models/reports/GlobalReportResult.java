package com.group3.ems.view_models.reports;

/**
 * Unified DTO for System Admin Global Reports.
 *
 * @author group3
 */

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public record GlobalReportResult(
        GlobalReportType reportType,
        String reportName,
        LocalDate fromDate,
        LocalDate toDate,
        List<KpiItem> kpis,
        List<SummaryRow> summaryRows,
        ChartBlock charts,
        List<ColumnSpec> detailColumns,
        List<Map<String, Object>> detailRows
) {
    public record KpiItem(String label, String value) {}

    public record SummaryRow(String metric, String value) {}

    public record ColumnSpec(String key, String header) {}

    public record PieSlice(String label, long value) {}

    public record CategoryValue(String category, long value) {}

    public record TrendPoint(LocalDate day, long value) {}

    public record ChartBlock(
            String pie1Title,
            List<PieSlice> pie1,
            String pie2Title,
            List<PieSlice> pie2,
            String barTitle,
            List<CategoryValue> bar,
            String lineTitle,
            List<TrendPoint> line
    ) {}
}



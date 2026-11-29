package com.ferry.util;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/** 服务端内联 SVG 图表：不依赖外部脚本或网络资源。 */
public final class SvgChartUtil {
    private static final int WIDTH = 820;

    private SvgChartUtil() {
    }

    public static String lineChart(List<Map<String, Object>> rows, String labelKey,
            String valueKey, String ariaLabel) {
        if (rows == null || rows.isEmpty()) return emptyChart();

        double max = maxValue(rows, valueKey);
        int height = 250;
        int left = 54;
        int right = 24;
        int top = 22;
        int bottom = 42;
        double plotWidth = WIDTH - left - right;
        double plotHeight = height - top - bottom;
        double step = rows.size() == 1 ? 0 : plotWidth / (rows.size() - 1);
        int labelStride = Math.max(1, (int) Math.ceil(rows.size() / 8.0));

        StringBuilder svg = openSvg(ariaLabel, height);
        for (int i = 0; i <= 4; i++) {
            double y = top + plotHeight - plotHeight * i / 4.0;
            double value = max * i / 4.0;
            svg.append("<line x1=\"").append(left).append("\" y1=\"").append(dec(y))
               .append("\" x2=\"").append(WIDTH - right).append("\" y2=\"").append(dec(y))
               .append("\" class=\"chart-grid-line\"/>");
            svg.append("<text x=\"").append(left - 8).append("\" y=\"").append(dec(y + 4))
               .append("\" text-anchor=\"end\" class=\"chart-axis-text\">")
               .append(number(value)).append("</text>");
        }

        StringBuilder points = new StringBuilder();
        StringBuilder area = new StringBuilder();
        for (int i = 0; i < rows.size(); i++) {
            Map<String, Object> row = rows.get(i);
            double value = numberValue(row, valueKey);
            double x = left + (rows.size() == 1 ? plotWidth / 2 : i * step);
            double y = top + plotHeight * (1 - value / max);
            if (points.length() > 0) points.append(' ');
            points.append(dec(x)).append(',').append(dec(y));
            if (area.length() == 0) area.append(dec(x)).append(',').append(dec(top + plotHeight));
            area.append(' ').append(dec(x)).append(',').append(dec(y));
            svg.append("<circle cx=\"").append(dec(x)).append("\" cy=\"").append(dec(y))
               .append("\" r=\"4\" class=\"chart-point\"><title>")
               .append(HtmlUtil.escape(row.get(labelKey))).append("：")
               .append(number(value)).append("</title></circle>");
            if (i % labelStride == 0 || i == rows.size() - 1) {
                svg.append("<text x=\"").append(dec(x)).append("\" y=\"").append(height - 16)
                   .append("\" text-anchor=\"middle\" class=\"chart-axis-text\">")
                   .append(HtmlUtil.escape(row.get(labelKey))).append("</text>");
            }
        }
        area.append(' ').append(dec(left + (rows.size() == 1 ? plotWidth / 2 : plotWidth)))
            .append(',').append(dec(top + plotHeight));
        svg.append("<polygon points=\"").append(area).append("\" class=\"chart-area\"/>");
        svg.append("<polyline points=\"").append(points).append("\" class=\"chart-line\"/>");
        svg.append("</svg>");
        return svg.toString();
    }

    public static String barChart(List<Map<String, Object>> rows, String labelKey,
            String valueKey, String suffix, String ariaLabel) {
        if (rows == null || rows.isEmpty()) return emptyChart();

        int limit = Math.min(8, rows.size());
        double max = maxValue(rows.subList(0, limit), valueKey);
        int rowHeight = 32;
        int top = 18;
        int bottom = 18;
        int height = top + limit * rowHeight + bottom;
        int left = 180;
        int right = 92;
        double plotWidth = WIDTH - left - right;

        StringBuilder svg = openSvg(ariaLabel, height);
        for (int i = 0; i < limit; i++) {
            Map<String, Object> row = rows.get(i);
            double value = numberValue(row, valueKey);
            double width = value <= 0 ? 0 : Math.max(2, plotWidth * value / max);
            double y = top + i * rowHeight;
            String label = shortLabel(row.get(labelKey), 13);
            svg.append("<text x=\"").append(left - 10).append("\" y=\"").append(y + 20)
               .append("\" text-anchor=\"end\" class=\"chart-axis-text\">")
               .append(HtmlUtil.escape(label)).append("</text>");
            svg.append("<rect x=\"").append(left).append("\" y=\"").append(y + 6)
               .append("\" width=\"").append(dec(width)).append("\" height=\"18\" rx=\"5\" ")
               .append("class=\"chart-bar\"><title>")
               .append(HtmlUtil.escape(row.get(labelKey))).append("：")
               .append(number(value)).append(HtmlUtil.escape(suffix)).append("</title></rect>");
            svg.append("<text x=\"").append(dec(left + width + 8)).append("\" y=\"").append(y + 20)
               .append("\" class=\"chart-value-text\">").append(number(value))
               .append(HtmlUtil.escape(suffix)).append("</text>");
        }
        svg.append("</svg>");
        return svg.toString();
    }

    private static StringBuilder openSvg(String ariaLabel, int height) {
        return new StringBuilder("<svg class=\"report-chart\" viewBox=\"0 0 ")
                .append(WIDTH).append(' ').append(height)
                .append("\" role=\"img\" aria-label=\"")
                .append(HtmlUtil.escape(ariaLabel)).append("\"><title>")
                .append(HtmlUtil.escape(ariaLabel)).append("</title>");
    }

    private static String emptyChart() {
        return "<div class=\"chart-empty\">所选条件下暂无可视化数据</div>";
    }

    private static double maxValue(List<Map<String, Object>> rows, String valueKey) {
        double max = 0;
        for (Map<String, Object> row : rows) {
            max = Math.max(max, numberValue(row, valueKey));
        }
        return max <= 0 ? 1 : max * 1.08;
    }

    private static double numberValue(Map<String, Object> row, String key) {
        Object value = row == null ? null : row.get(key);
        if (value == null) return 0;
        try {
            return Double.parseDouble(String.valueOf(value));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static String shortLabel(Object value, int maxLength) {
        String text = value == null ? "" : String.valueOf(value).trim();
        return text.length() <= maxLength ? text : text.substring(0, maxLength - 1) + "…";
    }

    private static String number(double value) {
        if (Math.abs(value - Math.rint(value)) < 0.0001) {
            return String.valueOf((long) Math.rint(value));
        }
        return String.format(Locale.ROOT, "%.1f", value);
    }

    private static String dec(double value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }
}

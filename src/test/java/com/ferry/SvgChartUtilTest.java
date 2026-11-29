package com.ferry;

import com.ferry.util.SvgChartUtil;
import org.junit.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class SvgChartUtilTest {

    @Test
    public void emptyRowsRenderAccessibleEmptyState() {
        assertEquals("<div class=\"chart-empty\">所选条件下暂无可视化数据</div>",
                SvgChartUtil.lineChart(new ArrayList<Map<String, Object>>(),
                        "period", "ticket_count", "趋势"));
    }

    @Test
    public void lineChartEscapesLabelsAndDrawsSeries() {
        List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
        rows.add(row("2026-11-01<script>", "12"));
        rows.add(row("2026-11-02", "20"));

        String svg = SvgChartUtil.lineChart(rows, "period", "ticket_count",
                "售票\"趋势");

        assertTrue(svg.contains("<polyline"));
        assertTrue(svg.contains("chart-line"));
        assertTrue(svg.contains("2026-11-01&lt;script&gt;"));
        assertFalse(svg.contains("<script>"));
        assertTrue(svg.contains("售票&quot;趋势"));
    }

    @Test
    public void barChartLimitsRowsAndFormatsValues() {
        List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
        for (int i = 1; i <= 10; i++) {
            rows.add(row("航线 " + i, String.valueOf(i * 10)));
        }

        String svg = SvgChartUtil.barChart(rows, "name", "value", "%", "上座率");

        assertTrue(svg.contains("航线 8"));
        assertFalse(svg.contains("航线 9"));
        assertTrue(svg.contains("80%"));
        assertEquals(8, count(svg, "<rect "));
    }

    private Map<String, Object> row(String name, String value) {
        Map<String, Object> row = new LinkedHashMap<String, Object>();
        row.put("period", name);
        row.put("name", name);
        row.put("ticket_count", value);
        row.put("value", value);
        return row;
    }

    private int count(String text, String token) {
        int count = 0;
        int index = 0;
        while ((index = text.indexOf(token, index)) >= 0) {
            count++;
            index += token.length();
        }
        return count;
    }
}

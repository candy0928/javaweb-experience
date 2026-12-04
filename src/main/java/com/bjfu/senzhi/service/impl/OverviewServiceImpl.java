package com.bjfu.senzhi.service.impl;

import com.bjfu.senzhi.mapper.OverviewMapper;
import com.bjfu.senzhi.service.OverviewService;
import com.bjfu.senzhi.util.StatusDict;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class OverviewServiceImpl implements OverviewService {

    @Autowired
    private OverviewMapper mapper;

    @Override
    @Transactional(readOnly = true)
    public Map<String, Object> overview() {
        Map<String, Object> data = new LinkedHashMap<String, Object>();
        data.put("species", nz(mapper.speciesCounts()));
        data.put("samples", nz(mapper.sampleCounts()));
        data.put("observations", nz(mapper.observationCounts()));
        data.put("users", nz(mapper.userCounts()));
        data.put("content", nz(mapper.contentCounts()));
        data.put("field", nz(mapper.fieldCounts()));
        data.put("todos", nz(mapper.todos()));
        data.put("topSpecies", topSpeciesSamples(5));
        data.put("taskStatus", taskStatusDistribution());
        data.put("trend", observationTrend(7));
        data.put("areas", areaMapPoints());
        return data;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Map<String, Object>> observationTrend(int days) {
        int span = days <= 0 ? 7 : days;
        Map<String, Long> byDay = new HashMap<String, Long>();
        for (Map<String, Object> row : mapper.observationTrend(span)) {
            Object day = row.get("day");
            Object total = row.get("total");
            if (day != null && total != null) {
                byDay.put(String.valueOf(day), Long.valueOf(String.valueOf(total)));
            }
        }
        // 补零：没有观察的日期也要出现在趋势里，否则折线会"跳天"
        List<Map<String, Object>> series = new ArrayList<Map<String, Object>>();
        LocalDate today = LocalDate.now();
        for (int i = span - 1; i >= 0; i--) {
            String key = today.minusDays(i).toString();
            Long value = byDay.get(key);
            Map<String, Object> point = new LinkedHashMap<String, Object>();
            point.put("day", key);
            point.put("label", key.substring(5));           // MM-dd
            point.put("total", value == null ? Long.valueOf(0) : value);
            series.add(point);
        }
        long max = 0;
        for (Map<String, Object> point : series) {
            long value = Long.parseLong(String.valueOf(point.get("total")));
            if (value > max) {
                max = value;
            }
        }
        for (Map<String, Object> point : series) {
            long value = Long.parseLong(String.valueOf(point.get("total")));
            point.put("percent", max == 0 ? Integer.valueOf(0) : Integer.valueOf((int) Math.round(value * 100.0 / max)));
        }
        return series;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Map<String, Object>> topSpeciesSamples(int limit) {
        int size = limit <= 0 ? 5 : limit;
        List<Map<String, Object>> rows = mapper.topSpeciesSamples(size);
        long max = 0;
        for (Map<String, Object> row : rows) {
            Object total = row.get("total");
            long value = total == null ? 0 : Long.parseLong(String.valueOf(total));
            row.put("total", Long.valueOf(value));
            if (value > max) {
                max = value;
            }
        }
        // 百分比用于柱状图宽度；全为 0 时统一 0，避免除零
        for (Map<String, Object> row : rows) {
            long value = Long.parseLong(String.valueOf(row.get("total")));
            row.put("percent", max == 0 ? Integer.valueOf(0) : Integer.valueOf((int) Math.round(value * 100.0 / max)));
        }
        return rows;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Map<String, Object>> taskStatusDistribution() {
        List<Map<String, Object>> rows = mapper.taskStatusDistribution();
        long total = 0;
        for (Map<String, Object> row : rows) {
            long value = Long.parseLong(String.valueOf(row.get("total")));
            row.put("total", Long.valueOf(value));
            row.put("label", StatusDict.label(StatusDict.TASK, String.valueOf(row.get("name"))));
            total += value;
        }
        for (Map<String, Object> row : rows) {
            long value = Long.parseLong(String.valueOf(row.get("total")));
            row.put("percent", total == 0 ? Integer.valueOf(0) : Integer.valueOf((int) Math.round(value * 100.0 / total)));
        }
        return rows;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Map<String, Object>> areaMapPoints() {
        List<Map<String, Object>> rows = mapper.areaMapPoints();
        if (rows == null || rows.isEmpty()) {
            return rows;
        }
        double minLng = Double.MAX_VALUE, maxLng = -Double.MAX_VALUE;
        double minLat = Double.MAX_VALUE, maxLat = -Double.MAX_VALUE;
        for (Map<String, Object> row : rows) {
            double lng = toDouble(row.get("lng"));
            double lat = toDouble(row.get("lat"));
            minLng = Math.min(minLng, lng); maxLng = Math.max(maxLng, lng);
            minLat = Math.min(minLat, lat); maxLat = Math.max(maxLat, lat);
        }
        double spanLng = Math.max(0.0001, maxLng - minLng);
        double spanLat = Math.max(0.0001, maxLat - minLat);
        for (Map<String, Object> row : rows) {
            double lng = toDouble(row.get("lng"));
            double lat = toDouble(row.get("lat"));
            // 归一化到 6%~94%，避免点贴在边框上；纬度向上，所以 y 取反
            row.put("x", Integer.valueOf((int) Math.round(6 + (lng - minLng) / spanLng * 88)));
            row.put("y", Integer.valueOf((int) Math.round(94 - (lat - minLat) / spanLat * 88)));
            row.put("tasks", Long.valueOf(String.valueOf(row.get("tasks") == null ? "0" : row.get("tasks"))));
        }
        return rows;
    }

    private double toDouble(Object value) {
        try {
            return value == null ? 0d : Double.parseDouble(String.valueOf(value));
        } catch (NumberFormatException e) {
            return 0d;
        }
    }

    /** 空值兜底：MyBatis 在没有任何行时可能返回 null，统一转成空 Map 便于页面取值 */
    private Map<String, Object> nz(Map<String, Object> row) {
        return row == null ? new LinkedHashMap<String, Object>() : row;
    }
}

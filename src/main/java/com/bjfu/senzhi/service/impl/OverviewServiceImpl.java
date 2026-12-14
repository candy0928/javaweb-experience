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

    @Autowired//自动注入mapper，用来发 SQL。
    private OverviewMapper mapper;

    @Override//重写接口定义的方法
    @Transactional(readOnly = true)//只读事务。告诉数据库：这个方法只查询、不改数据；
    public Map<String, Object> overview(Map<String, Object> f) {
        Long orgId = asLong(f.get("orgId"));
        Long areaId = asLong(f.get("areaId"));
        String category = asString(f.get("category"));
        String from = asString(f.get("from"));
        String to = asString(f.get("to"));

        Map<String, Object> data = new LinkedHashMap<String, Object>();
        data.put("species", nz(mapper.speciesCounts(category)));
        data.put("samples", nz(mapper.sampleCounts(orgId, areaId, category, from, to)));
        data.put("observations", nz(mapper.observationCounts(orgId, areaId, category, from, to)));
        data.put("users", nz(mapper.userCounts()));
        data.put("content", nz(mapper.contentCounts(from, to)));
        data.put("field", nz(mapper.fieldCounts(orgId, areaId, from, to)));
        data.put("todos", nz(mapper.todos(from, to)));
        data.put("topSpecies", topSpeciesSamples(5, orgId, areaId, category, from, to));
        data.put("taskStatus", taskStatus(orgId, areaId, from, to));
        data.put("trend", trend(7, orgId, areaId, category));
        data.put("areas", areaPoints(orgId));
        return data;
    }

    @Override
    @Transactional(readOnly = true)
    public Map<String, Object> filterOptions(Long orgId) {
        Map<String, Object> options = new LinkedHashMap<String, Object>();
        options.put("orgs", mapper.orgOptions());
        options.put("areas", mapper.areaOptions(orgId));
        return options;
    }

    @Override
    @Transactional(readOnly = true)
    public Map<String, Object> sampleDetail(Map<String, Object> f, int pageNum, int pageSize) {
        Long speciesId = asLong(f.get("speciesId"));
        Long orgId = asLong(f.get("orgId"));
        Long areaId = asLong(f.get("areaId"));
        String category = asString(f.get("category"));
        String from = asString(f.get("from"));
        String to = asString(f.get("to"));
        String mediaType = asString(f.get("mediaType"));

        int page = pageNum < 1 ? 1 : pageNum;
        int total = mapper.countSample(speciesId, orgId, areaId, category, mediaType, from, to);
        int totalPages = total == 0 ? 1 : (total + pageSize - 1) / pageSize;
        if (page > totalPages) {
            page = totalPages;
        }
        List<Map<String, Object>> rows =
                mapper.selectSamplePage(speciesId, orgId, areaId, category, from, to, mediaType, (page - 1) * pageSize, pageSize);

        Map<String, Object> out = new LinkedHashMap<String, Object>();
        out.put("rows", rows == null ? new ArrayList<Map<String, Object>>() : rows);
        out.put("total", Integer.valueOf(total));
        out.put("pageNum", Integer.valueOf(page));
        out.put("totalPages", Integer.valueOf(totalPages));
        out.put("counts", nz(mapper.sampleFilteredCounts(speciesId, orgId, areaId, category, mediaType, from, to)));
        return out;
    }

    private List<Map<String, Object>> topSpeciesSamples(int limit, Long orgId, Long areaId,
                                                        String category, String from, String to) {
        List<Map<String, Object>> rows = mapper.topSpeciesSamples(limit, orgId, areaId, category, from, to);
        long max = 0;
        for (Map<String, Object> row : rows) {
            long value = toLong(row.get("total"));
            row.put("total", Long.valueOf(value));
            row.put("image", Long.valueOf(toLong(row.get("image"))));
            row.put("audio", Long.valueOf(toLong(row.get("audio"))));
            if (value > max) {
                max = value;
            }
        }
        for (Map<String, Object> row : rows) {
            long value = toLong(row.get("total"));
            row.put("percent", max == 0 ? Integer.valueOf(0) : Integer.valueOf((int) Math.round(value * 100.0 / max)));
        }
        return rows;
    }

    private List<Map<String, Object>> taskStatus(Long orgId, Long areaId, String from, String to) {
        List<Map<String, Object>> rows = mapper.taskStatusDistribution(orgId, areaId, from, to);
        long total = 0;
        for (Map<String, Object> row : rows) {
            long value = toLong(row.get("total"));
            row.put("total", Long.valueOf(value));
            row.put("label", StatusDict.label(StatusDict.TASK, String.valueOf(row.get("name"))));
            total += value;
        }
        for (Map<String, Object> row : rows) {
            long value = toLong(row.get("total"));
            row.put("percent", total == 0 ? Integer.valueOf(0) : Integer.valueOf((int) Math.round(value * 100.0 / total)));
        }
        return rows;
    }

    private List<Map<String, Object>> trend(int days, Long orgId, Long areaId, String category) {
        int span = days <= 0 ? 7 : days;
        Map<String, Long> byDay = new HashMap<String, Long>();
        for (Map<String, Object> row : mapper.observationTrend(span, orgId, areaId, category)) {
            Object day = row.get("day");
            Object total = row.get("total");
            if (day != null && total != null) {
                byDay.put(String.valueOf(day), Long.valueOf(toLong(total)));
            }
        }
        List<Map<String, Object>> series = new ArrayList<Map<String, Object>>();
        LocalDate today = LocalDate.now();
        for (int i = span - 1; i >= 0; i--) {
            String key = today.minusDays(i).toString();
            Long value = byDay.get(key);
            Map<String, Object> point = new LinkedHashMap<String, Object>();
            point.put("day", key);
            point.put("label", key.substring(5));
            point.put("total", value == null ? Long.valueOf(0) : value);
            series.add(point);
        }
        long max = 0;
        for (Map<String, Object> point : series) {
            long value = toLong(point.get("total"));
            if (value > max) {
                max = value;
            }
        }
        for (Map<String, Object> point : series) {
            long value = toLong(point.get("total"));
            point.put("percent", max == 0 ? Integer.valueOf(0) : Integer.valueOf((int) Math.round(value * 100.0 / max)));
        }
        return series;
    }

    private List<Map<String, Object>> areaPoints(Long orgId) {
        List<Map<String, Object>> rows = mapper.areaMapPoints(orgId);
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
            row.put("x", Integer.valueOf((int) Math.round(6 + (lng - minLng) / spanLng * 88)));
            row.put("y", Integer.valueOf((int) Math.round(94 - (lat - minLat) / spanLat * 88)));
            row.put("tasks", Long.valueOf(toLong(row.get("tasks"))));
            row.put("observations", Long.valueOf(toLong(row.get("observations"))));
        }
        return rows;
    }

    private Map<String, Object> nz(Map<String, Object> row) {
        return row == null ? new LinkedHashMap<String, Object>() : row;
    }

    private long toLong(Object value) {
        try {
            return value == null ? 0L : Long.parseLong(String.valueOf(value));
        } catch (NumberFormatException e) {
            return 0L;
        }
    }

    private double toDouble(Object value) {
        try {
            return value == null ? 0d : Double.parseDouble(String.valueOf(value));
        } catch (NumberFormatException e) {
            return 0d;
        }
    }

    private Long asLong(Object value) {
        if (value == null) {
            return null;
        }
        String text = String.valueOf(value).trim();
        if (text.isEmpty()) {
            return null;
        }
        try {
            return Long.valueOf(text);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private String asString(Object value) {
        if (value == null) {
            return null;
        }
        String text = String.valueOf(value).trim();
        return text.isEmpty() ? null : text;
    }
}

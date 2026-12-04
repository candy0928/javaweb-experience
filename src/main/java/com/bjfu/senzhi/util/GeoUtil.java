package com.bjfu.senzhi.util;

/**
 * 地理小工具：圆形 → 多边形 GeoJSON。
 *
 * <p>作业区模块（{@code AreaServiceImpl}）内部已有一份私有实现，
 * 样点模块也要用同一套算法（否则"圆形区域内 / 外"两边判出来不一样），
 * 所以抽到工具类；作业区那边暂不改动，避免今天动已测通的代码。</p>
 */
public final class GeoUtil {

    /** 地球平均半径（米），与作业区模块一致 */
    public static final double EARTH_RADIUS_M = 6371000.0;

    private GeoUtil() {
    }

    /**
     * 圆心 + 半径 → 64 边形 GeoJSON（首尾闭合）。
     *
     * <p>半径换算成度数时除以"每度多少米"，<b>不要再乘 180/π</b>——
     * 早期前端就是因为多乘一次，圆大了 57 倍。</p>
     */
    public static String circleGeoJson(double lng, double lat, double radiusM) {
        final int n = 64;
        double meterPerLat = EARTH_RADIUS_M * Math.PI / 180.0;
        double meterPerLng = EARTH_RADIUS_M * Math.cos(Math.toRadians(lat)) * Math.PI / 180.0;
        double dLat = radiusM / meterPerLat;
        double dLng = radiusM / meterPerLng;

        double[][] pts = new double[n][2];
        for (int i = 0; i < n; i++) {
            double t = 2 * Math.PI * i / n;
            pts[i][0] = lng + dLng * Math.cos(t);
            pts[i][1] = lat + dLat * Math.sin(t);
        }

        StringBuilder sb = new StringBuilder(1024);
        sb.append("{\"type\":\"Polygon\",\"coordinates\":[[");
        for (int i = 0; i < n; i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append('[').append(round6(pts[i][0])).append(',').append(round6(pts[i][1])).append(']');
        }
        sb.append(",[").append(round6(pts[0][0])).append(',').append(round6(pts[0][1])).append("]]]}");
        return sb.toString();
    }

    /** 保留 6 位小数（与 DECIMAL(10,6) 字段精度一致） */
    public static double round6(double v) {
        return Math.round(v * 1e6) / 1e6;
    }
}

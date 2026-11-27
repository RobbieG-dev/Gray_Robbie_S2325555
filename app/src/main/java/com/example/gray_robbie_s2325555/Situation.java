package com.example.gray_robbie_s2325555;

import android.graphics.Color;
import android.location.Location;

import java.time.Duration;
import java.time.OffsetDateTime;

public class Situation implements java.io.Serializable {
    public String id = "";
    public String type = "";
    public String comment = "";
    public String startTime = "";
    public String endTime = "";
    public String delays = "";
    public String road = "";
    public String direction = "";
    public String location = "";
    public String lanesOpen = "";
    public String lanesRestricted = "";
    public String probability = "";
    public String updated = "";
    public double fromLat, fromLon, toLat, toLon;

    public long getDurationDays() {
        if (startTime == null || endTime == null || startTime.isEmpty() || endTime.isEmpty()) return -1;
        try {
            return Duration.between(OffsetDateTime.parse(startTime), OffsetDateTime.parse(endTime)).toDays();
        } catch (Exception e) {
            return -1;
        }
    }

    public int getDurationColour() {
        long d = getDurationDays();
        if (d < 0) return Color.GRAY;
        if (d <= 30) return Color.rgb(46, 125, 50);
        if (d <= 365) return Color.rgb(249, 168, 37);
        return Color.rgb(198, 40, 40);
    }

    public double distanceKmFrom(double lat, double lon) {
        double sLat = fromLat, sLon = fromLon;
        if (sLat == 0 && sLon == 0) {
            sLat = toLat;
            sLon = toLon;
        }
        if (sLat == 0 && sLon == 0) return -1;
        float[] r = new float[1];
        Location.distanceBetween(lat, lon, sLat, sLon, r);
        return r[0] / 1000.0;
    }

    public boolean matches(String q) {
        if (q == null || q.isEmpty()) return true;
        String s = q.toLowerCase();
        return comment.toLowerCase().contains(s)
                || road.toLowerCase().contains(s)
                || location.toLowerCase().contains(s);
    }

    public int getIconResId() {
        String t = type == null ? "" : type.toLowerCase();
        if (t.contains("work") || t.contains("maintenance") || t.contains("construction")) return R.drawable.ic_roadworks;
        if (t.contains("clos")) return R.drawable.ic_road_closed;
        if (t.contains("accident")) return R.drawable.ic_accident;
        if (t.contains("abnormal") || t.contains("congestion")) return R.drawable.ic_congestion;
        if (t.contains("environment") || t.contains("weather")) return R.drawable.ic_weather;
        if (t.contains("lane") || t.contains("restrict") || t.contains("obstruction")) return R.drawable.ic_lane_restriction;
        if (t.contains("hazard") || t.contains("incident")) return R.drawable.ic_incident;
        return R.drawable.ic_info;
    }

    @Override
    public String toString() {
        return id + " | " + type + " | " + startTime + "\n" + comment;
    }
}
package com.example.gray_robbie_s2325555;

import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import org.osmdroid.config.Configuration;
import org.osmdroid.config.IConfigurationProvider;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.BoundingBox;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Polyline;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class MapActivity extends AppCompatActivity {
    private MapView map;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        IConfigurationProvider cfg = Configuration.getInstance();
        cfg.load(getApplicationContext(), getSharedPreferences("osmdroid", MODE_PRIVATE));
        File base = new File(getCacheDir(), "osmdroid");
        cfg.setOsmdroidBasePath(base);
        cfg.setOsmdroidTileCache(new File(base, "tiles"));
        cfg.setUserAgentValue("GlasgowTrafficCoursework/1.0 (S2325555; student project)");

        setContentView(R.layout.activity_map);
        setTitle("Map");

        map = findViewById(R.id.map);
        map.setTileSource(TileSourceFactory.OpenTopo);
        map.setMultiTouchControls(true);
        map.getController().setZoom(7.0);
        map.getController().setCenter(new GeoPoint(56.5, -4.2));

        List<Situation> shown = MainActivity.shownSituations;
        List<GeoPoint> allPoints = new ArrayList<>();
        int plotted = 0;

        for (Situation s : shown) {
            boolean hasFrom = !(s.fromLat == 0 && s.fromLon == 0);
            boolean hasTo = !(s.toLat == 0 && s.toLon == 0);
            if (!hasFrom && !hasTo) continue;

            GeoPoint start = hasFrom ? new GeoPoint(s.fromLat, s.fromLon) : new GeoPoint(s.toLat, s.toLon);
            int colour = s.getDurationColour();

            if (hasFrom && hasTo && (s.fromLat != s.toLat || s.fromLon != s.toLon)) {
                GeoPoint end = new GeoPoint(s.toLat, s.toLon);
                List<GeoPoint> pts = new ArrayList<>();
                pts.add(start);
                pts.add(end);
                Polyline line = new Polyline();
                line.setPoints(pts);
                line.getOutlinePaint().setColor(colour);
                line.getOutlinePaint().setStrokeWidth(10f);
                map.getOverlays().add(line);
                allPoints.add(end);
            }

            Drawable pin = ContextCompat.getDrawable(this, R.drawable.ic_pin).mutate();
            pin.setTint(colour);

            Marker m = new Marker(map);
            m.setPosition(start);
            m.setTitle(s.type);
            m.setSnippet(s.comment);
            m.setIcon(pin);
            map.getOverlays().add(m);
            allPoints.add(start);
            plotted++;
        }

        if (allPoints.size() > 1) {
            final BoundingBox box = BoundingBox.fromGeoPoints(allPoints);
            map.addOnFirstLayoutListener((v, l, t, r, b) -> map.zoomToBoundingBox(box, false, 100));
        } else if (allPoints.size() == 1) {
            map.getController().setZoom(12.0);
            map.getController().setCenter(allPoints.get(0));
        }

        Toast.makeText(this, "Showing " + plotted + " of " + shown.size() + " on map",
                Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        map.onResume();
    }

    @Override
    protected void onPause() {
        super.onPause();
        map.onPause();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        map.onDetach();
    }
}
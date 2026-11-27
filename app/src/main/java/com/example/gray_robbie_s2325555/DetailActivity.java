package com.example.gray_robbie_s2325555;

import android.graphics.Color;
import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class DetailActivity extends AppCompatActivity {
    private static final DateTimeFormatter FMT =
            DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", Locale.UK);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_detail);

        Situation s = (Situation) getIntent().getSerializableExtra("situation");
        if (s == null) {
            finish();
            return;
        }

        TextView typeView = findViewById(R.id.detailType);
        typeView.setText(readable(s.type));
        typeView.setCompoundDrawablesWithIntrinsicBounds(s.getIconResId(), 0, 0, 0);
        typeView.setCompoundDrawablePadding(16);

        long days = s.getDurationDays();
        typeView.setTextColor(days >= 0 ? s.getDurationColour() : Color.DKGRAY);

        StringBuilder body = new StringBuilder();
        body.append(s.comment);

        body.append("\n\nLOCATION");
        line(body, "Road", s.road);
        line(body, "Direction", readable(s.direction));
        line(body, "Details", s.location);
        if (hasPoint(s.fromLat, s.fromLon)) {
            line(body, "From", s.fromLat + ", " + s.fromLon);
        }
        if (hasPoint(s.toLat, s.toLon)) {
            line(body, "To", s.toLat + ", " + s.toLon);
        }

        body.append("\n\nVALIDITY");
        line(body, "Start", format(s.startTime));
        line(body, "End", s.endTime.isEmpty() ? "Not specified" : format(s.endTime));
        if (days >= 0) {
            line(body, "Duration", days + (days == 1 ? " day" : " days"));
        }

        body.append("\n\nIMPACT");
        line(body, "Lanes open", s.lanesOpen);
        line(body, "Lanes restricted", s.lanesRestricted);
        line(body, "Delays", readable(s.delays));
        line(body, "Likelihood", readable(s.probability));

        body.append("\n\nINFORMATION");
        line(body, "Last updated", format(s.updated));
        line(body, "Reference", s.id);

        ((TextView) findViewById(R.id.detailBody)).setText(body.toString());
    }

    private static void line(StringBuilder sb, String label, String value) {
        if (value == null || value.isEmpty()) return;
        sb.append("\n").append(label).append(": ").append(value);
    }

    private static boolean hasPoint(double lat, double lon) {
        return !(lat == 0 && lon == 0);
    }

    private static String format(String iso) {
        if (iso == null || iso.isEmpty()) return "";
        try {
            return OffsetDateTime.parse(iso)
                    .atZoneSameInstant(ZoneId.of("Europe/London"))
                    .format(FMT);
        } catch (Exception e) {
            return iso;
        }
    }

    private static String readable(String camel) {
        if (camel == null || camel.isEmpty()) return "";
        String spaced = camel.replaceAll("([a-z])([A-Z])", "$1 $2").toLowerCase();
        return Character.toUpperCase(spaced.charAt(0)) + spaced.substring(1);
    }
}
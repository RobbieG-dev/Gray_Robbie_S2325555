/*  Mobile Platform Development - 1st diet 26/27 */

//
// Name                 Robbie Gray
// Student ID           S2325555
// Programme of Study   MOBILE PLATFORM DEVLEOPMENT
//

package com.example.gray_robbie_s2325555;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.View.OnClickListener;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity implements OnClickListener {
    private RecyclerView incidentList;
    private Button startButton;
    private Button roadworksButton;
    private Button mapButton;
    private EditText roadSearch;
    private Spinner distanceSpinner;

    private static List<Situation> allSituations = new ArrayList<>();
    static List<Situation> shownSituations = new ArrayList<>();
    private static String lastTitle = "Traffic Scotland";
    private static String currentFeedUrl = null;

    private static final double HOME_LAT = 55.8668;
    private static final double HOME_LON = -4.2500;
    private static final double[] RADII_KM = {0, 5, 10, 25, 50, 100};
    private static final String[] RADII_LABELS = {
            "Any distance", "Within 5 km", "Within 10 km",
            "Within 25 km", "Within 50 km", "Within 100 km"};

    private static final long REFRESH_MS = 5 * 60 * 1000;
    private final Handler refreshHandler = new Handler(Looper.getMainLooper());
    private final Runnable refreshTask = new Runnable() {
        @Override
        public void run() {
            if (currentFeedUrl != null) loadFeed(currentFeedUrl);
            refreshHandler.postDelayed(this, REFRESH_MS);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        incidentList = findViewById(R.id.incidentList);
        incidentList.setLayoutManager(new LinearLayoutManager(this));

        startButton = findViewById(R.id.startButton);
        startButton.setOnClickListener(this);
        roadworksButton = findViewById(R.id.roadworksButton);
        roadworksButton.setOnClickListener(this);
        mapButton = findViewById(R.id.mapButton);
        mapButton.setOnClickListener(this);

        roadSearch = findViewById(R.id.roadSearch);
        roadSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence c, int a, int b, int d) { }
            @Override public void onTextChanged(CharSequence c, int a, int b, int d) { }
            @Override public void afterTextChanged(Editable e) { showList(); }
        });

        distanceSpinner = findViewById(R.id.distanceSpinner);
        distanceSpinner.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, RADII_LABELS));
        distanceSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                showList();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) { }
        });

        showList();

        if (savedInstanceState == null && allSituations.isEmpty()) {
            loadFeed(TrafficRepository.UNPLANNED_URL);
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.main_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_refresh) {
            loadFeed(currentFeedUrl != null ? currentFeedUrl : TrafficRepository.UNPLANNED_URL);
            return true;
        } else if (id == R.id.action_map) {
            startActivity(new Intent(this, MapActivity.class));
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshHandler.removeCallbacks(refreshTask);
        refreshHandler.postDelayed(refreshTask, REFRESH_MS);
    }

    @Override
    protected void onPause() {
        super.onPause();
        refreshHandler.removeCallbacks(refreshTask);
    }

    @Override
    public void onClick(View view) {
        int id = view.getId();
        if (id == R.id.roadworksButton) {
            loadFeed(TrafficRepository.ROADWORKS_URL);
        } else if (id == R.id.mapButton) {
            startActivity(new Intent(this, MapActivity.class));
        } else {
            loadFeed(TrafficRepository.UNPLANNED_URL);
        }
    }

    private void loadFeed(String feedUrl) {
        currentFeedUrl = feedUrl;
        TrafficRepository.getInstance(this).load(feedUrl, new TrafficRepository.Callback() {
            @Override
            public void onData(List<Situation> data, boolean fromCache, long timestampMillis) {
                allSituations = data;
                String time = new SimpleDateFormat("HH:mm:ss", Locale.UK).format(new Date(timestampMillis));
                lastTitle = fromCache
                        ? "Offline - saved " + time
                        : "Updated " + time;
                if (isFinishing() || isDestroyed()) return;
                showList();
                if (fromCache) {
                    Toast.makeText(MainActivity.this,
                            "No connection. Showing last saved data.", Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onError(String message) {
                if (isFinishing() || isDestroyed()) return;
                Toast.makeText(MainActivity.this, message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void showList() {
        String q = roadSearch.getText().toString().trim();
        int pos = Math.max(0, distanceSpinner.getSelectedItemPosition());
        double radius = RADII_KM[pos];

        List<Situation> shown = new ArrayList<>();
        for (Situation s : allSituations) {
            boolean textOk = s.matches(q);
            boolean distOk = true;
            if (radius > 0) {
                double d = s.distanceKmFrom(HOME_LAT, HOME_LON);
                distOk = d >= 0 && d <= radius;
            }
            if (textOk && distOk) shown.add(s);
        }
        shownSituations = shown;
        incidentList.setAdapter(new IncidentAdapter(shown, s -> {
            Intent intent = new Intent(MainActivity.this, DetailActivity.class);
            intent.putExtra("situation", s);
            startActivity(intent);
        }));
        updateTitle();
    }

    private void updateTitle() {
        int total = allSituations.size();
        int shown = shownSituations.size();
        if (total == 0) {
            setTitle(lastTitle);
        } else if (shown == total) {
            setTitle(lastTitle + " (" + total + ")");
        } else {
            setTitle(lastTitle + " (" + shown + " of " + total + ")");
        }
    }
}
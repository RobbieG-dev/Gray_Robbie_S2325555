package com.example.gray_robbie_s2325555;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class TrafficRepository {
    private static final String TAG = "TrafficRepository";

    public static final String UNPLANNED_URL =
            "https://datex2.trafficscotland.org/rest/2.3/publications/UnplannedEvents/Content.xml";
    public static final String ROADWORKS_URL =
            "https://datex2.trafficscotland.org/rest/2.3/publications/CurrentRoadworks/Content.xml";

    public interface Callback {
        void onData(List<Situation> data, boolean fromCache, long timestampMillis);
        void onError(String message);
    }

    private static TrafficRepository instance;

    public static synchronized TrafficRepository getInstance(Context context) {
        if (instance == null) {
            instance = new TrafficRepository(context.getApplicationContext());
        }
        return instance;
    }

    private final Context appContext;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private TrafficRepository(Context context) {
        this.appContext = context;
    }

    public void load(final String feedUrl, final Callback callback) {
        executor.execute(() -> {
            String xml = download(feedUrl);
            boolean fromCache = false;
            long timestamp = System.currentTimeMillis();

            if (xml == null) {
                File cache = cacheFile(feedUrl);
                xml = readCache(cache);
                fromCache = true;
                timestamp = cache.lastModified();
            }
            if (xml == null) {
                postError(callback, "No connection and no saved data yet.");
                return;
            }

            try {
                List<Situation> parsed = TrafficParser.parse(xml);
                Log.d(TAG, "Parsed " + parsed.size() + " situations (fromCache=" + fromCache + ")");


                if (!fromCache) writeCache(cacheFile(feedUrl), xml);
                final boolean cached = fromCache;
                final long ts = timestamp;
                mainHandler.post(() -> callback.onData(parsed, cached, ts));
            } catch (Exception e) {
                Log.e(TAG, "Parsing failed: " + e);
                postError(callback, "Could not read the traffic data.");
            }
        });
    }

    private void postError(Callback callback, String message) {
        mainHandler.post(() -> callback.onError(message));
    }

    private String download(String feedUrl) {
        HttpURLConnection conn = null;
        try {
            Log.d(TAG, "Fetching: " + feedUrl);
            conn = (HttpURLConnection) new URL(feedUrl).openConnection();
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(15000);
            String credentials = BuildConfig.TRAFFIC_CLIENT_ID + ":" + BuildConfig.TRAFFIC_CLIENT_KEY;
            conn.setRequestProperty("Authorization",
                    Base64.getEncoder().encodeToString(credentials.getBytes()));

            int code = conn.getResponseCode();
            Log.d(TAG, "HTTP code: " + code);
            if (code != HttpURLConnection.HTTP_OK) return null;

            StringBuilder sb = new StringBuilder();
            try (BufferedReader in = new BufferedReader(
                    new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = in.readLine()) != null) {
                    sb.append(line).append('\n');
                }
            }
            String result = sb.toString();
            Log.d(TAG, "Downloaded chars: " + result.length());

            int i = result.indexOf("<?");
            if (i < 0) {
                Log.e(TAG, "No XML received from " + feedUrl);
                return null;
            }
            return result.substring(i);
        } catch (IOException e) {
            Log.e(TAG, "Download failed: " + e);
            return null;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private File cacheFile(String feedUrl) {
        return new File(appContext.getFilesDir(), "feed_" + Math.abs(feedUrl.hashCode()) + ".xml");
    }

    private String readCache(File file) {
        try {
            if (!file.exists()) return null;
            return new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
        } catch (IOException e) {
            Log.e(TAG, "Cache read failed: " + e);
            return null;
        }
    }

    private void writeCache(File file, String xml) {
        try {
            Files.write(file.toPath(), xml.getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            Log.e(TAG, "Cache write failed: " + e);
        }
    }
}
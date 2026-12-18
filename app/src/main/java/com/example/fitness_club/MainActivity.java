
package com.example.fitness_club;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {

    private Button btnGetStarted;
    private TextView txtSkip;

    private static final String SUPABASE_URL =
            "https://fbbceblwcpmkmrgypcgm.supabase.co";

    private static final String SUPABASE_PUBLISHABLE_KEY =
            "sb_publishable_zfX9ZvGbiwC2g67MZkIEkA_bkbJy8Uz";

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        // Restore previously selected theme
        android.content.SharedPreferences preferences =
                getSharedPreferences("AppSettings", MODE_PRIVATE);

        int savedTheme = preferences.getInt("theme", 0);

        if (savedTheme == 1) {
            androidx.appcompat.app.AppCompatDelegate.setDefaultNightMode(
                    androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_NO);

        } else if (savedTheme == 2) {
            androidx.appcompat.app.AppCompatDelegate.setDefaultNightMode(
                    androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_YES);

        } else {
            androidx.appcompat.app.AppCompatDelegate.setDefaultNightMode(
                    androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
        }


        super.onCreate(savedInstanceState);

        String refreshToken = SessionManager.getRefreshToken(this);

        // No saved session: display welcome screen.
        if (refreshToken == null || refreshToken.isEmpty()) {
            showWelcomeScreen();
            return;
        }

        // Existing access token is still valid.
        if (SessionManager.isAccessTokenValid(this)) {
            openDashboard();
            return;
        }

        // Access token expired: refresh it.
        refreshSession(refreshToken);
    }

    private void showWelcomeScreen() {
        setContentView(R.layout.activity_main);

        btnGetStarted = findViewById(R.id.btnGetStarted);
        txtSkip = findViewById(R.id.txtSkip);

        btnGetStarted.setOnClickListener(v -> openLoginScreen());
        txtSkip.setOnClickListener(v -> openLoginScreen());
    }

    private void openLoginScreen() {
        startActivity(new Intent(
                MainActivity.this,
                LoginActivity.class
        ));
    }

    private void openDashboard() {
        startActivity(new Intent(
                MainActivity.this,
                DashboardActivity.class
        ));
        finish();
    }

    private void refreshSession(String oldRefreshToken) {

        executor.execute(() -> {

            HttpURLConnection connection = null;

            try {
                URL url = new URL(
                        SUPABASE_URL +
                                "/auth/v1/token?grant_type=refresh_token"
                );

                connection = (HttpURLConnection) url.openConnection();
                connection.setRequestMethod("POST");
                connection.setConnectTimeout(15000);
                connection.setReadTimeout(15000);
                connection.setDoOutput(true);

                connection.setRequestProperty(
                        "Content-Type", "application/json"
                );

                connection.setRequestProperty(
                        "apikey", SUPABASE_PUBLISHABLE_KEY
                );

                JSONObject requestBody = new JSONObject();
                requestBody.put("refresh_token", oldRefreshToken);

                try (OutputStream output = connection.getOutputStream()) {
                    output.write(requestBody.toString()
                            .getBytes(StandardCharsets.UTF_8));
                }

                int statusCode = connection.getResponseCode();

                InputStream input = (statusCode >= 200 &&
                        statusCode < 300)
                        ? connection.getInputStream()
                        : connection.getErrorStream();

                ByteArrayOutputStream buffer =
                        new ByteArrayOutputStream();

                if (input != null) {
                    try (InputStream stream = input) {
                        byte[] data = new byte[4096];
                        int count;

                        while ((count = stream.read(data)) != -1) {
                            buffer.write(data, 0, count);
                        }
                    }
                }

                String response = buffer.toString("UTF-8");

                if (statusCode >= 200 && statusCode < 300) {

                    JSONObject session = new JSONObject(response);

                    SessionManager.saveSession(this, session);

                    runOnUiThread(this::openDashboard);

                } else {

                    if (statusCode == 400 || statusCode == 401) {
                        SessionManager.clearSession(this);
                    }

                    runOnUiThread(() -> {
                        showWelcomeScreen();

                        Toast.makeText(
                                this,
                                "Please sign in to continue.",
                                Toast.LENGTH_LONG
                        ).show();
                    });
                }

            } catch (Exception e) {

                Log.e("SESSION_REFRESH", "Refresh failed", e);

                // Keep saved tokens if this was only a network error.
                runOnUiThread(() -> {
                    showWelcomeScreen();

                    Toast.makeText(
                            this,
                            "Network error. Please try again.",
                            Toast.LENGTH_LONG
                    ).show();
                });

            } finally {
                if (connection != null) {
                    connection.disconnect();
                }
            }
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdownNow();
    }
}

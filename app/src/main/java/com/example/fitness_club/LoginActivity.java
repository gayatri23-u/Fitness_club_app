
package com.example.fitness_club;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.util.Patterns;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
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

public class LoginActivity extends AppCompatActivity {

    private EditText edtEmail, edtPassword;
    private Button btnLogin;
    private ImageView btnBack;
    private TextView txtRegister, txtForgotPassword;

    private static final String SUPABASE_URL =
            "https://fbbceblwcpmkmrgypcgm.supabase.co";

    private static final String SUPABASE_PUBLISHABLE_KEY =
            "sb_publishable_zfX9ZvGbiwC2g67MZkIEkA_bkbJy8Uz";

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        // Initialize views
        edtEmail = findViewById(R.id.edtEmail);
        edtPassword = findViewById(R.id.edtPassword);
        btnLogin = findViewById(R.id.btnLogin);
        btnBack = findViewById(R.id.btnBack);
        txtRegister = findViewById(R.id.txtRegister);
        txtForgotPassword = findViewById(R.id.txtForgotPassword);

        // Back button
        btnBack.setOnClickListener(v -> finish());

        // Registration screen
        txtRegister.setOnClickListener(v -> {
            Intent intent = new Intent(
                    LoginActivity.this,
                    RegisterActivity.class
            );
            startActivity(intent);
        });

        // Forgot password screen
        txtForgotPassword.setOnClickListener(v -> {
            Intent intent = new Intent(
                    LoginActivity.this,
                    ForgotPasswordActivity.class
            );
            startActivity(intent);
        });

        // Login button
        btnLogin.setOnClickListener(v -> validateLogin());
    }

    private void validateLogin() {

        String email = edtEmail.getText().toString().trim();
        String password = edtPassword.getText().toString();

        // Email validation
        if (email.isEmpty()) {
            edtEmail.setError("Please enter your email");
            edtEmail.requestFocus();
            return;
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            edtEmail.setError("Enter a valid email address");
            edtEmail.requestFocus();
            return;
        }

        // Password validation
        if (password.isEmpty()) {
            edtPassword.setError("Please enter your password");
            edtPassword.requestFocus();
            return;
        }

        // Supabase key validation
        if (SUPABASE_PUBLISHABLE_KEY == null ||
                SUPABASE_PUBLISHABLE_KEY.isEmpty() ||
                SUPABASE_PUBLISHABLE_KEY.equals(
                        "YOUR_SUPABASE_PUBLISHABLE_KEY")) {

            Toast.makeText(
                    this,
                    "Please configure your Supabase publishable key.",
                    Toast.LENGTH_LONG
            ).show();

            return;
        }

        btnLogin.setEnabled(false);
        btnLogin.setText("Signing in...");

        executor.execute(() -> {

            HttpURLConnection connection = null;

            try {

                URL url = new URL(
                        SUPABASE_URL +
                                "/auth/v1/token?grant_type=password"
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
                        "Accept", "application/json"
                );

                connection.setRequestProperty(
                        "apikey", SUPABASE_PUBLISHABLE_KEY
                );

                // Create login request
                JSONObject requestBody = new JSONObject();
                requestBody.put("email", email);
                requestBody.put("password", password);

                byte[] body = requestBody.toString()
                        .getBytes(StandardCharsets.UTF_8);

                try (OutputStream output = connection.getOutputStream()) {
                    output.write(body);
                }

                // Read response
                int statusCode = connection.getResponseCode();

                InputStream input =
                        (statusCode >= 200 && statusCode < 300)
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

                    // Save Supabase session
                    JSONObject sessionResponse =
                            new JSONObject(response);

                    SessionManager.saveSession(
                            LoginActivity.this,
                            sessionResponse
                    );

                    runOnUiThread(() -> {

                        btnLogin.setEnabled(true);
                        btnLogin.setText("Login");

                        Toast.makeText(
                                LoginActivity.this,
                                "Login successful!",
                                Toast.LENGTH_SHORT
                        ).show();

                        // Open dashboard
                        Intent intent = new Intent(
                                LoginActivity.this,
                                DashboardActivity.class
                        );

                        startActivity(intent);
                        finish();
                    });

                } else {

                    String message =
                            "Login failed. Please try again.";

                    try {
                        JSONObject error = new JSONObject(response);

                        message = error.optString(
                                "msg",
                                error.optString(
                                        "message",
                                        error.optString(
                                                "error_description",
                                                message
                                        )
                                )
                        );

                    } catch (Exception ignored) {
                        // Keep default error message
                    }

                    final String errorMessage = message;

                    runOnUiThread(() -> {

                        btnLogin.setEnabled(true);
                        btnLogin.setText("Login");

                        Toast.makeText(
                                LoginActivity.this,
                                errorMessage,
                                Toast.LENGTH_LONG
                        ).show();
                    });
                }

            } catch (Exception e) {

                Log.e("SUPABASE_LOGIN",
                        "Login connection error", e);

                runOnUiThread(() -> {

                    btnLogin.setEnabled(true);
                    btnLogin.setText("Login");

                    Toast.makeText(
                            LoginActivity.this,
                            "Connection error: " + e.getMessage(),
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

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

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class RegisterActivity extends AppCompatActivity {

    private static final String SUPABASE_URL =
            "https://fbbceblwcpmkmrgypcgm.supabase.co";

    // Never use an sb_secret_ or service-role key in the Android app.
    private static final String SUPABASE_PUBLISHABLE_KEY =
            "sb_publishable_zfX9ZvGbiwC2g67MZkIEkA_bkbJy8Uz";

    private EditText edtFullName, edtEmail;
    private EditText edtPassword, edtConfirmPassword;
    private Button btnRegister;
    private ImageView btnBack;
    private TextView txtLogin;

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        edtFullName = findViewById(R.id.edtFullName);
        edtEmail = findViewById(R.id.edtEmail);
        edtPassword = findViewById(R.id.edtPassword);
        edtConfirmPassword = findViewById(R.id.edtConfirmPassword);

        btnRegister = findViewById(R.id.btnRegister);
        btnBack = findViewById(R.id.btnBack);
        txtLogin = findViewById(R.id.txtLogin);

        btnBack.setOnClickListener(v -> finish());

        txtLogin.setOnClickListener(v -> openLoginScreen());

        btnRegister.setOnClickListener(v -> registerUser());
    }

    private void openLoginScreen() {
        Intent intent = new Intent(
                RegisterActivity.this,
                LoginActivity.class
        );
        startActivity(intent);
        finish();
    }

    private void registerUser() {
        String fullName =
                edtFullName.getText().toString().trim();

        String email =
                edtEmail.getText().toString().trim();

        String password =
                edtPassword.getText().toString();

        String confirmPassword =
                edtConfirmPassword.getText().toString();

        if (fullName.isEmpty()) {
            edtFullName.setError("Please enter your full name");
            edtFullName.requestFocus();
            return;
        }

        if (email.isEmpty()
                || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            edtEmail.setError("Please enter a valid email");
            edtEmail.requestFocus();
            return;
        }

        if (password.length() < 8) {
            edtPassword.setError(
                    "Password must contain at least 8 characters"
            );
            edtPassword.requestFocus();
            return;
        }

        if (!password.equals(confirmPassword)) {
            edtConfirmPassword.setError(
                    "Passwords do not match"
            );
            edtConfirmPassword.requestFocus();
            return;
        }

        // Supabase key validation
        String apiKey = SupabaseConfig.SUPABASE_PUBLISHABLE_KEY;

        if (apiKey == null ||
                apiKey.trim().isEmpty() ) {

            Toast.makeText(
                    this,
                    "Please configure your Supabase publishable key.",
                    Toast.LENGTH_LONG
            ).show();

            return;
        }

        btnRegister.setEnabled(false);
        btnRegister.setText("Creating account...");

        executor.execute(() -> {
            HttpURLConnection connection = null;

            try {
                URL url = new URL(
                        SUPABASE_URL + "/auth/v1/signup"
                );

                connection =
                        (HttpURLConnection) url.openConnection();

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

                JSONObject body = new JSONObject();
                body.put("email", email);
                body.put("password", password);

                JSONObject metadata = new JSONObject();
                metadata.put("full_name", fullName);
                body.put("data", metadata);

                try (OutputStream output =
                             connection.getOutputStream()) {
                    output.write(
                            body.toString().getBytes(
                                    StandardCharsets.UTF_8
                            )
                    );
                }

                int statusCode = connection.getResponseCode();

                InputStream stream =
                        statusCode >= 200 && statusCode < 300
                                ? connection.getInputStream()
                                : connection.getErrorStream();

                StringBuilder response = new StringBuilder();

                if (stream != null) {
                    try (BufferedReader reader =
                                 new BufferedReader(
                                         new InputStreamReader(
                                                 stream,
                                                 StandardCharsets.UTF_8
                                         ))) {
                        String line;
                        while ((line = reader.readLine()) != null) {
                            response.append(line);
                        }
                    }
                }

                if (statusCode >= 200 && statusCode < 300) {
                    runOnUiThread(() -> {
                        btnRegister.setEnabled(true);
                        btnRegister.setText("Create Account");

                        Toast.makeText(
                                RegisterActivity.this,
                                "Account created. Check your email if confirmation is required.",
                                Toast.LENGTH_LONG
                        ).show();

                        Intent intent = new Intent(
                                RegisterActivity.this,
                                LoginActivity.class
                        );
                        intent.putExtra("registered_email", email);
                        startActivity(intent);
                        finish();
                    });

                } else {
                    JSONObject errorJson =
                            new JSONObject(response.toString());

                    String message = errorJson.optString(
                            "msg",
                            errorJson.optString(
                                    "message",
                                    errorJson.optString(
                                            "error_description",
                                            errorJson.optString(
                                                    "error",
                                                    "Registration failed. HTTP "
                                                            + statusCode
                                            )
                                    )
                            )
                    );

                    Log.e("SupabaseRegister",
                            "HTTP " + statusCode + ": " + response);

                    runOnUiThread(() -> {
                        btnRegister.setEnabled(true);
                        btnRegister.setText("Create Account");

                        Toast.makeText(
                                RegisterActivity.this,
                                message,
                                Toast.LENGTH_LONG
                        ).show();
                    });
                }

            } catch (Exception e) {
                Log.e("SupabaseRegister",
                        "Registration request failed", e);

                runOnUiThread(() -> {
                    btnRegister.setEnabled(true);
                    btnRegister.setText("Create Account");

                    Toast.makeText(
                            RegisterActivity.this,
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

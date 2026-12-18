package com.example.fitness_club;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import android.util.Log;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ForgotPasswordActivity extends AppCompatActivity {

    private EditText edtEmail;
    private Button btnResetPassword;
    private ImageView btnBack;
    private TextView txtLogin;

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();

    private static final String SUPABASE_URL =
            "https://fbbceblwcpmkmrgypcgm.supabase.co";

    // Never use an sb_secret_ or service-role key in the Android app.
    private static final String SUPABASE_PUBLISHABLE_KEY =
            "sb_publishable_zfX9ZvGbiwC2g67MZkIEkA_bkbJy8Uz";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_forgot_password);

        edtEmail = findViewById(R.id.edtEmail);
        btnResetPassword = findViewById(R.id.btnResetPassword);
        btnBack = findViewById(R.id.btnBack);
        txtLogin = findViewById(R.id.txtLogin);

        btnBack.setOnClickListener(v -> {
            Intent intent = new Intent(
                    ForgotPasswordActivity.this,
                    LoginActivity.class
            );
            startActivity(intent);
            finish();
        });

        txtLogin.setOnClickListener(v -> {
            Intent intent = new Intent(
                    ForgotPasswordActivity.this,
                    LoginActivity.class
            );
            startActivity(intent);
            finish();
        });

        btnResetPassword.setOnClickListener(v -> sendResetEmail());
    }

    private void sendResetEmail() {

        String email = edtEmail.getText().toString().trim();

        if (email.isEmpty()) {
            edtEmail.setError("Please enter your email");
            edtEmail.requestFocus();
            return;
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            edtEmail.setError("Please enter a valid email address");
            edtEmail.requestFocus();
            return;
        }

        btnResetPassword.setEnabled(false);
        btnResetPassword.setText("Sending...");

        executor.execute(() -> {

            HttpURLConnection connection = null;

            try {
                String redirectUrl = URLEncoder.encode(
                        "fitnessclub://reset-password",
                        "UTF-8"
                );

                URL url = new URL(
                        SUPABASE_URL
                                + "/auth/v1/recover?redirect_to="
                                + redirectUrl
                );

                connection = (HttpURLConnection)
                        url.openConnection();

                connection.setRequestMethod("POST");
                connection.setConnectTimeout(15000);
                connection.setReadTimeout(15000);
                connection.setDoOutput(true);

                connection.setRequestProperty(
                        "Content-Type",
                        "application/json"
                );

                connection.setRequestProperty(
                        "apikey",
                        SUPABASE_PUBLISHABLE_KEY
                );

                JSONObject body = new JSONObject();
                body.put("email", email);

                byte[] requestBody = body.toString()
                        .getBytes(StandardCharsets.UTF_8);

                try (OutputStream os = connection.getOutputStream()) {
                    os.write(requestBody);
                }

                int responseCode = connection.getResponseCode();

                InputStream responseStream =
                        responseCode >= 200 && responseCode < 300
                                ? connection.getInputStream()
                                : connection.getErrorStream();

                StringBuilder responseMessage = new StringBuilder();

                if (responseStream != null) {
                    try (BufferedReader reader =
                                 new BufferedReader(
                                         new InputStreamReader(
                                                 responseStream,
                                                 StandardCharsets.UTF_8
                                         ))) {

                        String line;

                        while ((line = reader.readLine()) != null) {
                            responseMessage.append(line);
                        }
                    }
                }

                if (responseCode >= 200 && responseCode < 300) {

                    runOnUiThread(() -> {
                        Toast.makeText(
                                ForgotPasswordActivity.this,
                                "If this email is registered, a reset link will be sent.",
                                Toast.LENGTH_LONG
                        ).show();

                        btnResetPassword.setEnabled(true);
                        btnResetPassword.setText("Send Reset Link");
                    });

                } else {

                    Log.e(
                            "ForgotPassword",
                            "HTTP " + responseCode
                                    + ": " + responseMessage
                    );

                    String errorDetails =
                            "HTTP " + responseCode
                                    + ": " + responseMessage;

                    runOnUiThread(() -> Toast.makeText(
                            ForgotPasswordActivity.this,
                            errorDetails,
                            Toast.LENGTH_LONG
                    ).show());
                }

            } catch (Exception e) {

                Log.e(
                        "ForgotPassword",
                        "Reset request failed",
                        e
                );

                runOnUiThread(() -> Toast.makeText(
                        ForgotPasswordActivity.this,
                        "Network error. Check your connection and URL.",
                        Toast.LENGTH_LONG
                ).show());

            } finally {

                if (connection != null) {
                    connection.disconnect();
                }

                runOnUiThread(() -> {
                    btnResetPassword.setEnabled(true);
                    btnResetPassword.setText("Send Reset Link");
                });
            }
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdownNow();
    }
}
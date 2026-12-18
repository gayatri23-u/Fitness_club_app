package com.example.fitness_club;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Patterns;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONObject;

import java.io.InputStream;
import java.io.OutputStream;
import java.io.ByteArrayOutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ResetPasswordActivity extends AppCompatActivity {

    private EditText edtNewPassword, edtConfirmPassword;
    private Button btnUpdatePassword;
    private ImageView btnBack;
    private TextView txtLogin;

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();

    private static final String SUPABASE_URL =
            "https://fbbceblwcpmkmrgypcgm.supabase.co";

    // Never use an sb_secret_ or service-role key in the Android app.
    private static final String SUPABASE_PUBLISHABLE_KEY =
            "sb_publishable_zfX9ZvGbiwC2g67MZkIEkA_bkbJy8Uz";
    private String recoveryAccessToken = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_reset_password);

        edtNewPassword = findViewById(R.id.edtNewPassword);
        edtConfirmPassword = findViewById(R.id.edtConfirmPassword);
        btnUpdatePassword = findViewById(R.id.btnUpdatePassword);
        btnBack = findViewById(R.id.btnBack);
        txtLogin = findViewById(R.id.txtLogin);

        // Read the recovery token from the incoming deep link.
        readRecoveryLink(getIntent().getData());

        btnBack.setOnClickListener(v -> openLogin());
        txtLogin.setOnClickListener(v -> openLogin());

        btnUpdatePassword.setOnClickListener(v -> updatePassword());
    }

    private void readRecoveryLink(Uri uri) {
        if (uri == null) {
            showInvalidRecoveryLink();
            return;
        }

        // Supabase implicit-flow recovery links place tokens
        // in the URL fragment after the # symbol.
        String fragment = uri.getFragment();

        if (fragment != null) {
            Uri fragmentUri = Uri.parse(
                    "https://recovery.local/?" + fragment
            );

            String type = fragmentUri.getQueryParameter("type");

            if ("recovery".equals(type)) {
                recoveryAccessToken =
                        fragmentUri.getQueryParameter("access_token");
            }
        }

        // Some links may put parameters in the query instead.
        if (recoveryAccessToken == null) {
            String type = uri.getQueryParameter("type");

            if ("recovery".equals(type)) {
                recoveryAccessToken =
                        uri.getQueryParameter("access_token");
            }
        }

        if (recoveryAccessToken == null ||
                recoveryAccessToken.isEmpty()) {
            showInvalidRecoveryLink();
        }
    }

    private void showInvalidRecoveryLink() {
        btnUpdatePassword.setEnabled(false);

        Toast.makeText(
                this,
                "Invalid or expired recovery link. Request a new one.",
                Toast.LENGTH_LONG
        ).show();
    }

    private void updatePassword() {
        if (recoveryAccessToken == null ||
                recoveryAccessToken.isEmpty()) {
            showInvalidRecoveryLink();
            return;
        }

        String password =
                edtNewPassword.getText().toString();

        String confirmPassword =
                edtConfirmPassword.getText().toString();

        if (password.isEmpty()) {
            edtNewPassword.setError("Enter your new password");
            edtNewPassword.requestFocus();
            return;
        }

        if (password.length() < 8) {
            edtNewPassword.setError(
                    "Password must contain at least 8 characters"
            );
            edtNewPassword.requestFocus();
            return;
        }

        if (confirmPassword.isEmpty()) {
            edtConfirmPassword.setError(
                    "Please confirm your password"
            );
            edtConfirmPassword.requestFocus();
            return;
        }

        if (!password.equals(confirmPassword)) {
            edtConfirmPassword.setError(
                    "Passwords do not match"
            );
            edtConfirmPassword.requestFocus();
            return;
        }

        btnUpdatePassword.setEnabled(false);
        btnUpdatePassword.setText("Updating...");

        executor.execute(() -> {
            HttpURLConnection connection = null;
            int responseCode = -1;

            try {
                URL url = new URL(
                        SUPABASE_URL + "/auth/v1/user"
                );

                connection = (HttpURLConnection)
                        url.openConnection();

                connection.setRequestMethod("PUT");
                connection.setConnectTimeout(15000);
                connection.setReadTimeout(15000);
                connection.setDoOutput(true);

                connection.setRequestProperty(
                        "Content-Type", "application/json"
                );
                connection.setRequestProperty(
                        "apikey", SUPABASE_PUBLISHABLE_KEY
                );
                connection.setRequestProperty(
                        "Authorization",
                        "Bearer " + recoveryAccessToken
                );

                JSONObject body = new JSONObject();
                body.put("password", password);

                byte[] data = body.toString().getBytes(
                        StandardCharsets.UTF_8
                );

                try (OutputStream os =
                             connection.getOutputStream()) {
                    os.write(data);
                }

                responseCode = connection.getResponseCode();

                if (responseCode >= 200 &&
                        responseCode < 300) {
                    runOnUiThread(() -> {
                        Toast.makeText(
                                ResetPasswordActivity.this,
                                "Password updated successfully. Please log in.",
                                Toast.LENGTH_LONG
                        ).show();

                        openLogin();
                    });
                } else {
                    InputStream errorStream =
                            connection.getErrorStream();

                    String errorText = "";

                    if (errorStream != null) {
                        try (ByteArrayOutputStream output =
                                     new ByteArrayOutputStream()) {
                            byte[] buffer = new byte[1024];
                            int count;

                            while ((count =
                                    errorStream.read(buffer)) != -1) {
                                output.write(buffer, 0, count);
                            }

                            errorText = output.toString("UTF-8");
                        }
                    }

                    android.util.Log.e(
                            "ResetPassword",
                            "HTTP " + responseCode + ": " + errorText
                    );

                    runOnUiThread(() -> Toast.makeText(
                            ResetPasswordActivity.this,
                            "Could not update password. The link may have expired.",
                            Toast.LENGTH_LONG
                    ).show());
                }

            } catch (Exception e) {
                android.util.Log.e(
                        "ResetPassword",
                        "Password update failed",
                        e
                );

                runOnUiThread(() -> Toast.makeText(
                        ResetPasswordActivity.this,
                        "Network error. Please try again.",
                        Toast.LENGTH_LONG
                ).show());

            } finally {
                if (connection != null) {
                    connection.disconnect();
                }

                runOnUiThread(() -> {
                    btnUpdatePassword.setEnabled(true);
                    btnUpdatePassword.setText("Update Password");
                });
            }
        });
    }

    private void openLogin() {
        Intent intent = new Intent(
                ResetPasswordActivity.this,
                LoginActivity.class
        );

        intent.addFlags(
                Intent.FLAG_ACTIVITY_CLEAR_TOP |
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
        );

        startActivity(intent);
        finish();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdownNow();
    }
}

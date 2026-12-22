package com.example.fitness_club;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import androidx.appcompat.widget.SwitchCompat;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Calendar;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class AddCoachActivity extends AppCompatActivity {

    private EditText edtCoachName, edtCoachEmail, edtCoachPhone;
    private EditText edtCoachSpecialization, edtCoachExperience;
    private EditText edtCoachJoiningDate;

    private SwitchCompat switchCoachActive;
    private Button btnSaveCoach;
    private TextView btnBack;

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();

    // Use the same Supabase project configuration as MainActivity.
    private static final String SUPABASE_URL =
            "https://fbbceblwcpmkmrgypcgm.supabase.co";

    private static final String SUPABASE_PUBLISHABLE_KEY =
            "sb_publishable_zfX9ZvGbiwC2g67MZkIEkA_bkbJy8Uz";

    private String accessToken;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_coach);

        initializeViews();

        accessToken = SessionManager.getAccessToken(this);

        if (accessToken == null || accessToken.isEmpty()
                || !SessionManager.isAccessTokenValid(this)) {
            Toast.makeText(this,
                    "Your session has expired. Please log in again.",
                    Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        setupDatePicker();

        btnBack.setOnClickListener(v -> finish());

        btnSaveCoach.setOnClickListener(v -> validateAndSaveCoach());
    }

    private void initializeViews() {

        edtCoachName = findViewById(R.id.edtCoachName);
        edtCoachEmail = findViewById(R.id.edtCoachEmail);
        edtCoachPhone = findViewById(R.id.edtCoachPhone);

        edtCoachSpecialization =
                findViewById(R.id.edtCoachSpecialization);

        edtCoachExperience =
                findViewById(R.id.edtCoachExperience);

        edtCoachJoiningDate =
                findViewById(R.id.edtCoachJoiningDate);

        switchCoachActive = findViewById(R.id.switchCoachActive);

        btnSaveCoach = findViewById(R.id.btnSaveCoach);
        btnBack = findViewById(R.id.btnBack);
    }

    private void setupDatePicker() {

        edtCoachJoiningDate.setOnClickListener(v -> {

            Calendar calendar = Calendar.getInstance();

            DatePickerDialog dialog = new DatePickerDialog(
                    this,
                    (view, year, month, dayOfMonth) -> {

                        String date = String.format(
                                Locale.US,
                                "%02d/%02d/%04d",
                                dayOfMonth,
                                month + 1,
                                year
                        );

                        edtCoachJoiningDate.setText(date);
                    },
                    calendar.get(Calendar.YEAR),
                    calendar.get(Calendar.MONTH),
                    calendar.get(Calendar.DAY_OF_MONTH)
            );

            dialog.getDatePicker().setMaxDate(
                    System.currentTimeMillis()
            );

            dialog.show();
        });
    }

    private void validateAndSaveCoach() {

        String name = edtCoachName.getText().toString().trim();
        String email = edtCoachEmail.getText().toString().trim();
        String phone = edtCoachPhone.getText().toString().trim();

        String specialization =
                edtCoachSpecialization.getText().toString().trim();

        String experienceText =
                edtCoachExperience.getText().toString().trim();

        String joiningDate =
                edtCoachJoiningDate.getText().toString().trim();

        if (name.isEmpty()) {
            edtCoachName.setError("Enter coach name");
            edtCoachName.requestFocus();
            return;
        }

        if (!name.matches("^[\\p{L} .'-]+$")) {
            edtCoachName.setError("Enter a valid name");
            edtCoachName.requestFocus();
            return;
        }

        if (!email.isEmpty()
                && !android.util.Patterns.EMAIL_ADDRESS
                .matcher(email).matches()) {
            edtCoachEmail.setError("Enter a valid email");
            edtCoachEmail.requestFocus();
            return;
        }

        if (!phone.matches("[0-9]{10}")) {
            edtCoachPhone.setError("Enter a valid 10-digit phone number");
            edtCoachPhone.requestFocus();
            return;
        }

        if (specialization.isEmpty()) {
            edtCoachSpecialization.setError(
                    "Enter coach specialization");
            edtCoachSpecialization.requestFocus();
            return;
        }

        int experience = 0;

        if (!experienceText.isEmpty()) {
            try {
                experience = Integer.parseInt(experienceText);

                if (experience < 0 || experience > 100) {
                    edtCoachExperience.setError(
                            "Enter a valid experience");
                    return;
                }

            } catch (NumberFormatException e) {
                edtCoachExperience.setError(
                        "Enter a valid number");
                return;
            }
        }

        if (joiningDate.isEmpty()) {
            edtCoachJoiningDate.setError("Select joining date");
            return;
        }

        final int finalExperience = experience;

        btnSaveCoach.setEnabled(false);
        btnSaveCoach.setText("Saving...");

        executor.execute(() -> {

            try {
                String userId = getAuthenticatedUserId();

                String clubId = getOwnerClubId(userId);

                JSONObject coach = new JSONObject();

                coach.put("club_id", clubId);
                coach.put("coach_name", name);
                coach.put("email",
                        email.isEmpty() ? JSONObject.NULL : email);
                coach.put("phone", phone);
                coach.put("specialization", specialization);
                coach.put("experience_years", finalExperience);
                coach.put("joining_date", convertDate(joiningDate));
                coach.put("is_active", switchCoachActive.isChecked());

                insertCoach(coach);

                runOnUiThread(() -> {

                    Toast.makeText(
                            AddCoachActivity.this,
                            "Coach added successfully!",
                            Toast.LENGTH_LONG
                    ).show();

                    finish();
                });

            } catch (Exception e) {

                runOnUiThread(() -> {

                    btnSaveCoach.setEnabled(true);
                    btnSaveCoach.setText("Save Coach");

                    new android.app.AlertDialog.Builder(AddCoachActivity.this)
                            .setTitle("Supabase Error")
                            .setMessage(e.getMessage())
                            .setPositiveButton("OK", null)
                            .show();

                    android.util.Log.e("COACH_INSERT_ERROR",
                            "Failed to save coach", e);
                });
            }
        });
    }

    private String getAuthenticatedUserId() throws Exception {

        JSONObject user = request(
                "GET",
                "/auth/v1/user",
                null
        );

        String userId = user.optString("id", "");

        if (userId.isEmpty()) {
            throw new Exception("Unable to identify logged-in user");
        }

        return userId;
    }

    private String getOwnerClubId(String userId) throws Exception {

        String path = "/rest/v1/club_users"
                + "?user_id=eq." + userId
                + "&role=eq.owner"
                + "&select=club_id";

        JSONArray result = requestArray("GET", path, null);

        if (result.length() == 0) {
            throw new Exception(
                    "No club found for this owner account");
        }

        if (result.length() > 1) {
            throw new Exception(
                    "Multiple clubs found. Club selection is required.");
        }

        return result.getJSONObject(0).getString("club_id");
    }

    private void insertCoach(JSONObject coach) throws Exception {

        requestArray(
                "POST",
                "/rest/v1/coaches",
                coach
        );
    }

    private String convertDate(String date) throws Exception {

        java.text.SimpleDateFormat inputFormat =
                new java.text.SimpleDateFormat(
                        "dd/MM/yyyy", Locale.US);

        inputFormat.setLenient(false);

        java.util.Date parsed = inputFormat.parse(date);

        java.text.SimpleDateFormat outputFormat =
                new java.text.SimpleDateFormat(
                        "yyyy-MM-dd", Locale.US);

        return outputFormat.format(parsed);
    }

    private JSONObject request(
            String method,
            String path,
            JSONObject body
    ) throws Exception {

        HttpURLConnection connection = openConnection(method, path);

        if (body != null) {
            writeBody(connection, body);
        }

        int status = connection.getResponseCode();
        String response = readResponse(connection, status);

        connection.disconnect();

        if (status < 200 || status >= 300) {
            throw new Exception(response);
        }

        return new JSONObject(response);
    }

    private JSONArray requestArray(
            String method,
            String path,
            JSONObject body
    ) throws Exception {

        HttpURLConnection connection = openConnection(method, path);

        if (body != null) {
            writeBody(connection, body);
        }

        int status = connection.getResponseCode();
        String response = readResponse(connection, status);

        connection.disconnect();

        if (status < 200 || status >= 300) {
            throw new Exception(response);
        }

        return new JSONArray(response);
    }

    private HttpURLConnection openConnection(
            String method,
            String path
    ) throws Exception {

        URL url = new URL(SUPABASE_URL + path);

        HttpURLConnection connection =
                (HttpURLConnection) url.openConnection();

        connection.setRequestMethod(method);
        connection.setConnectTimeout(15000);
        connection.setReadTimeout(15000);

        connection.setRequestProperty(
                "apikey", SUPABASE_PUBLISHABLE_KEY);

        connection.setRequestProperty(
                "Authorization", "Bearer " + accessToken);

        connection.setRequestProperty(
                "Content-Type", "application/json");

        connection.setRequestProperty(
                "Accept", "application/json");

        //Fix for Supabase PGRST205 schema error

        connection.setRequestProperty("Accept-Profile", "public");
        connection.setRequestProperty("Content-Profile", "public");

        if (method.equals("POST")) {
            connection.setDoOutput(true);
            connection.setRequestProperty(
                    "Prefer", "return=representation");
        }

        return connection;
    }

    private void writeBody(
            HttpURLConnection connection,
            JSONObject body
    ) throws Exception {

        try (OutputStream output = connection.getOutputStream()) {
            output.write(body.toString().getBytes(StandardCharsets.UTF_8));
        }
    }

    private String readResponse(
            HttpURLConnection connection,
            int status
    ) throws Exception {

        InputStream input = (status >= 200 && status < 300)
                ? connection.getInputStream()
                : connection.getErrorStream();

        if (input == null) {
            return "";
        }

        ByteArrayOutputStream buffer =
                new ByteArrayOutputStream();

        try (InputStream stream = input) {

            byte[] data = new byte[4096];
            int count;

            while ((count = stream.read(data)) != -1) {
                buffer.write(data, 0, count);
            }
        }

        return buffer.toString("UTF-8");
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }
}

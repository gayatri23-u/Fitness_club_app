package com.example.fitness_club;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import android.graphics.Rect;
import android.widget.ScrollView;

import android.net.Uri;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.widget.ImageView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.UUID;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class EditMemberActivity extends AppCompatActivity {

    private EditText edtMemberName, edtMemberEmail, edtMemberPhone;
    private EditText edtMemberGender, edtMemberDob, edtMemberAddress;
    private EditText edtEmergencyName, edtEmergencyContact;
    private EditText edtHealthNotes;
    private EditText edtMembershipPlan, edtJoiningDate, edtExpiryDate;
    private ImageView imgMemberPhoto;
    private Button btnChooseMemberPhoto;

    private Uri selectedPhotoUri = null;
    private String existingPhotoPath = "";

    private ActivityResultLauncher<PickVisualMediaRequest>
            photoPickerLauncher;

    private Spinner spinnerAssignedCoach;
    private Spinner spinnerWorkoutClass, spinnerFitnessGoal;

    private Button btnUpdateMember;
    private TextView btnBack;
    private ScrollView scrollEditMember;

    private JSONObject memberData;
    private String editingMemberId = "";
    private String currentClubId = "";

    private final SimpleDateFormat displayFormat =
            new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());

    private final SimpleDateFormat databaseFormat =
            new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();

    private final List<CoachItem> coachList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_member);
        scrollEditMember = findViewById(R.id.scrollEditMember);

        displayFormat.setLenient(false);
        databaseFormat.setLenient(false);

        initializeViews();

        photoPickerLauncher = registerForActivityResult(
                new ActivityResultContracts.PickVisualMedia(),
                uri -> {
                    if (uri != null) {
                        selectedPhotoUri = uri;

                        imgMemberPhoto.setImageURI(uri);
                        imgMemberPhoto.setPadding(0, 0, 0, 0);
                        imgMemberPhoto.setScaleType(
                                ImageView.ScaleType.CENTER_CROP
                        );
                    }
                }
        );

        enableKeyboardAutoScroll();
        setupSpinners();
        setupDatePickers();

        try {
            String json = getIntent().getStringExtra("MEMBER_DATA");

            if (json == null || json.isEmpty()) {
                Toast.makeText(this, "Member details not received",
                        Toast.LENGTH_LONG).show();
                finish();
                return;
            }

            memberData = new JSONObject(json);
            editingMemberId = memberData.optString("id", "");
            existingPhotoPath = memberData.optString("photo_path", "");

            loadExistingMemberPhoto();

            if (editingMemberId.isEmpty()) {
                Toast.makeText(this, "Invalid member ID",
                        Toast.LENGTH_LONG).show();
                finish();
                return;
            }

        } catch (Exception e) {
            Toast.makeText(this, "Unable to load member details",
                    Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        btnBack.setOnClickListener(v -> finish());

        btnChooseMemberPhoto.setOnClickListener(v -> {
            photoPickerLauncher.launch(
                    new PickVisualMediaRequest.Builder()
                            .setMediaType(
                                    ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE
                            )
                            .build()
            );
        });

        btnUpdateMember.setOnClickListener(v -> updateMember());

        loadCoaches();
    }

    private void enableKeyboardAutoScroll() {

        EditText[] fields = {
                edtMemberName,
                edtMemberEmail,
                edtMemberPhone,
                edtMemberGender,
                edtMemberAddress,
                edtMembershipPlan,
                edtHealthNotes,
                edtEmergencyName,
                edtEmergencyContact
        };

        for (EditText field : fields) {

            field.setOnFocusChangeListener((view, hasFocus) -> {

                if (hasFocus) {
                    view.post(() -> {
                        Rect rect = new Rect();
                        view.getDrawingRect(rect);

                        scrollEditMember.offsetDescendantRectToMyCoords(view, rect);

                        scrollEditMember.requestChildRectangleOnScreen(
                                view, rect, true
                        );
                    });
                }
            });
        }
    }

    private void initializeViews() {

        btnBack = findViewById(R.id.btnBackEditMember);
        btnUpdateMember = findViewById(R.id.btnUpdateMember);

        edtMemberName = findViewById(R.id.edtMemberName);
        edtMemberEmail = findViewById(R.id.edtMemberEmail);
        edtMemberPhone = findViewById(R.id.edtMemberPhone);
        edtMemberGender = findViewById(R.id.edtMemberGender);
        edtMemberDob = findViewById(R.id.edtMemberDob);
        edtMemberAddress = findViewById(R.id.edtMemberAddress);
        imgMemberPhoto = findViewById(R.id.imgMemberPhoto);
        btnChooseMemberPhoto = findViewById(R.id.btnChooseMemberPhoto);

        edtEmergencyName = findViewById(R.id.edtEmergencyName);
        edtEmergencyContact = findViewById(R.id.edtEmergencyContact);
        edtHealthNotes = findViewById(R.id.edtHealthNotes);

        edtMembershipPlan = findViewById(R.id.edtMembershipPlan);
        edtJoiningDate = findViewById(R.id.edtJoiningDate);
        edtExpiryDate = findViewById(R.id.edtExpiryDate);

        spinnerAssignedCoach = findViewById(R.id.spinnerAssignedCoach);
        spinnerWorkoutClass = findViewById(R.id.spinnerWorkoutClass);
        spinnerFitnessGoal = findViewById(R.id.spinnerFitnessGoal);
    }

    private void setupSpinners() {

        String[] workoutClasses = {
                "Select Workout Class",
                "General Workout",
                "Zumba",
                "Aerobics",
                "Strength Workout",
                "Yoga"
        };

        String[] fitnessGoals = {
                "Select Fitness Goal",
                "Weight Loss",
                "Muscle Gain",
                "Strength Improvement",
                "Flexibility",
                "General Fitness"
        };

        setSpinnerAdapter(spinnerAssignedCoach,
                new String[]{"Loading coaches..."});

        setSpinnerAdapter(spinnerWorkoutClass, workoutClasses);
        setSpinnerAdapter(spinnerFitnessGoal, fitnessGoals);
    }

    private void setSpinnerAdapter(Spinner spinner, String[] items) {

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                items
        );

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        spinner.setAdapter(adapter);
    }

    private void setupDatePickers() {

        edtMemberDob.setOnClickListener(v ->
                showDatePicker(edtMemberDob, true));

        edtJoiningDate.setOnClickListener(v ->
                showDatePicker(edtJoiningDate, false));

        edtExpiryDate.setOnClickListener(v ->
                showDatePicker(edtExpiryDate, false));
    }

    private void showDatePicker(EditText editText, boolean isDob) {

        Calendar calendar = Calendar.getInstance();

        DatePickerDialog dialog = new DatePickerDialog(
                this,
                (view, year, month, day) -> {

                    String date = String.format(
                            Locale.getDefault(),
                            "%02d/%02d/%04d",
                            day, month + 1, year
                    );

                    editText.setText(date);
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
        );

        if (isDob) {
            dialog.getDatePicker().setMaxDate(
                    System.currentTimeMillis());
        }

        dialog.show();
    }


    private void loadCoaches() {

        executor.execute(() -> {

            try {
                String token = SessionManager.getAccessToken(this);

                if (token == null || token.isEmpty()) {
                    throw new Exception("Please log in again.");
                }

                String userId = getAuthenticatedUserId(token);

                currentClubId = getOwnerClubId(userId, token);

                if (currentClubId == null || currentClubId.isEmpty()) {
                    throw new Exception("No club found.");
                }

                String query = SupabaseConfig.SUPABASE_URL
                        + "/rest/v1/coaches?club_id=eq."
                        + URLEncoder.encode(currentClubId, "UTF-8")
                        + "&select=id,coach_name,is_active"
                        + "&is_active=eq.true"
                        + "&order=coach_name.asc";

                String response = request(query, "GET", null, token);

                JSONArray array = new JSONArray(response);

                List<CoachItem> loadedCoaches = new ArrayList<>();

                for (int i = 0; i < array.length(); i++) {
                    JSONObject object = array.getJSONObject(i);

                    loadedCoaches.add(new CoachItem(
                            object.getString("id"),
                            object.optString("coach_name", "Coach")
                    ));
                }

                runOnUiThread(() -> {

                    coachList.clear();
                    coachList.add(new CoachItem("", "Select Coach"));
                    coachList.addAll(loadedCoaches);

                    ArrayAdapter<CoachItem> adapter = new ArrayAdapter<>(
                            EditMemberActivity.this,
                            android.R.layout.simple_spinner_item,
                            coachList
                    );

                    adapter.setDropDownViewResource(
                            android.R.layout.simple_spinner_dropdown_item
                    );

                    spinnerAssignedCoach.setAdapter(adapter);
                    loadMemberDetails();

                });

            } catch (Exception e) {
                runOnUiThread(() -> Toast.makeText(
                        EditMemberActivity.this,
                        "Unable to load coaches: " + e.getMessage(),
                        Toast.LENGTH_LONG
                ).show());
            }
        });
    }


    private String getAuthenticatedUserId(String token) throws Exception {

        String response = request(
                SupabaseConfig.SUPABASE_URL + "/auth/v1/user",
                "GET",
                null,
                token
        );

        return new JSONObject(response).optString("id", null);
    }

    private String getOwnerClubId(String userId, String token) throws Exception {

        String query = SupabaseConfig.SUPABASE_URL
                + "/rest/v1/club_users?user_id=eq."
                + URLEncoder.encode(userId, "UTF-8")
                + "&role=eq.owner&select=club_id&limit=1";

        JSONArray array = new JSONArray(
                request(query, "GET", null, token)
        );

        if (array.length() == 0) {
            return null;
        }

        return array.getJSONObject(0).getString("club_id");
    }


    private String request(
            String urlString,
            String method,
            String body,
            String token
    ) throws Exception {

        HttpURLConnection connection = null;

        try {
            URL url = new URL(urlString);
            connection = (HttpURLConnection) url.openConnection();

            connection.setRequestMethod(method);
            connection.setConnectTimeout(15000);
            connection.setReadTimeout(15000);

            connection.setRequestProperty(
                    "apikey",
                    SupabaseConfig.SUPABASE_PUBLISHABLE_KEY
            );

            connection.setRequestProperty(
                    "Authorization",
                    "Bearer " + token
            );

            connection.setRequestProperty(
                    "Content-Type", "application/json"
            );

            connection.setRequestProperty(
                    "Accept-Profile", "public"
            );

            connection.setRequestProperty(
                    "Content-Profile", "public"
            );

            connection.setRequestProperty(
                    "Accept", "application/json"
            );

            if ("POST".equals(method) || "PATCH".equals(method)) {

                connection.setDoOutput(true);

                connection.setRequestProperty(
                        "Prefer", "return=representation"
                );

                try (OutputStream output = connection.getOutputStream()) {
                    output.write(body.getBytes("UTF-8"));
                }
            }

            int status = connection.getResponseCode();

            InputStream stream = (status >= 200 && status < 300)
                    ? connection.getInputStream()
                    : connection.getErrorStream();

            StringBuilder result = new StringBuilder();

            if (stream != null) {
                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(stream))) {

                    String line;

                    while ((line = reader.readLine()) != null) {
                        result.append(line);
                    }
                }
            }

            if (status < 200 || status >= 300) {
                throw new Exception("HTTP " + status + ": " + result);
            }

            return result.toString();

        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }


    private void loadMemberDetails() {

        executor.execute(() -> {

            try {
                String token = SessionManager.getAccessToken(this);

                String query = SupabaseConfig.SUPABASE_URL
                        + "/rest/v1/members?id=eq."
                        + URLEncoder.encode(editingMemberId, "UTF-8")
                        + "&select=*";

                String response = request(query, "GET", null, token);

                JSONArray array = new JSONArray(response);

                if (array.length() == 0) {
                    throw new Exception("Member not found.");
                }

                JSONObject member = array.getJSONObject(0);

                runOnUiThread(() -> populateEditForm(member));

            } catch (Exception e) {
                runOnUiThread(() -> Toast.makeText(
                        EditMemberActivity.this,
                        "Unable to load member: " + e.getMessage(),
                        Toast.LENGTH_LONG
                ).show());
            }
        });
    }

    private void populateEditForm(JSONObject member) {

        edtMemberName.setText(member.optString("member_name", ""));
        edtMemberEmail.setText(member.optString("email", ""));
        edtMemberPhone.setText(member.optString("phone", ""));
        edtMemberGender.setText(member.optString("gender", ""));
        edtMemberAddress.setText(member.optString("address", ""));

        edtEmergencyName.setText(
                member.optString("emergency_contact_name", ""));

        edtEmergencyContact.setText(
                member.optString("emergency_contact_phone", ""));

        edtHealthNotes.setText(
                member.optString("health_notes", ""));

        edtMembershipPlan.setText(
                member.optString("membership_plan", ""));

        edtMemberDob.setText(
                convertDatabaseDateToDisplay(
                        member.optString("date_of_birth", "")));

        edtJoiningDate.setText(
                convertDatabaseDateToDisplay(
                        member.optString("joining_date", "")));

        edtExpiryDate.setText(
                convertDatabaseDateToDisplay(
                        member.optString("expiry_date", "")));

        selectSpinnerItem(
                spinnerWorkoutClass,
                member.optString("workout_class", "")
        );

        selectSpinnerItem(
                spinnerFitnessGoal,
                member.optString("fitness_goal", "")
        );

        String coachId = member.optString("coach_id", "");

        for (int i = 0; i < coachList.size(); i++) {

            if (coachList.get(i).id.equals(coachId)) {
                spinnerAssignedCoach.setSelection(i);
                break;
            }
        }
    }

    private String convertDatabaseDateToDisplay(String date) {

        if (date == null || date.isEmpty() || date.equals("null")) {
            return "";
        }

        try {
            Date parsedDate = databaseFormat.parse(date);

            if (parsedDate != null) {
                return displayFormat.format(parsedDate);
            }

        } catch (ParseException e) {
            e.printStackTrace();
        }

        return date;
    }

    private void selectSpinnerItem(Spinner spinner, String value) {

        if (value == null || value.isEmpty()) return;

        for (int i = 0; i < spinner.getCount(); i++) {

            if (spinner.getItemAtPosition(i).toString()
                    .equalsIgnoreCase(value)) {

                spinner.setSelection(i);
                return;
            }
        }
    }



    private void updateMember() {

        String name = edtMemberName.getText().toString().trim();
        String phone = edtMemberPhone.getText().toString().trim();

        if (name.isEmpty()) {
            edtMemberName.setError("Enter member name");
            return;
        }

        if (!phone.matches("^[0-9]{10}$")) {
            edtMemberPhone.setError("Enter valid 10-digit phone number");
            return;
        }

        if (editingMemberId == null || editingMemberId.trim().isEmpty()) {
            Toast.makeText(this, "Invalid member ID",
                    Toast.LENGTH_LONG).show();
            return;
        }

        if (currentClubId == null || currentClubId.trim().isEmpty()) {
            Toast.makeText(this, "Club details not loaded. Try again.",
                    Toast.LENGTH_LONG).show();
            return;
        }

        String joining = edtJoiningDate.getText().toString().trim();
        String expiry = edtExpiryDate.getText().toString().trim();
        String dob = edtMemberDob.getText().toString().trim();

        if (joining.isEmpty() || expiry.isEmpty()) {
            Toast.makeText(this, "Enter joining and expiry dates",
                    Toast.LENGTH_LONG).show();
            return;
        }

        btnUpdateMember.setEnabled(false);

        executor.execute(() -> {

            try {

                String token = SessionManager.getAccessToken(this);

                if (token == null || token.isEmpty()) {
                    throw new Exception("Please log in again.");
                }

                JSONObject member = new JSONObject();

                member.put("member_name", name);
                member.put("email",
                        edtMemberEmail.getText().toString().trim());
                member.put("phone", phone);
                member.put("gender",
                        edtMemberGender.getText().toString().trim());
                member.put("address",
                        edtMemberAddress.getText().toString().trim());

                member.put("emergency_contact_name",
                        edtEmergencyName.getText().toString().trim());

                member.put("emergency_contact_phone",
                        edtEmergencyContact.getText().toString().trim());

                member.put("health_notes",
                        edtHealthNotes.getText().toString().trim());

                member.put("membership_plan",
                        edtMembershipPlan.getText().toString().trim());

                member.put("date_of_birth",
                        dob.isEmpty()
                                ? JSONObject.NULL
                                : convertDate(dob));

                member.put("joining_date", convertDate(joining));
                member.put("expiry_date", convertDate(expiry));

                CoachItem coach =
                        (CoachItem) spinnerAssignedCoach.getSelectedItem();

                member.put("coach_id",
                        coach == null || coach.id.isEmpty()
                                ? JSONObject.NULL
                                : coach.id);

                member.put("workout_class",
                        spinnerWorkoutClass.getSelectedItem().toString());

                member.put("fitness_goal",
                        spinnerFitnessGoal.getSelectedItem().toString());

                // Update only the selected member belonging to this club
                String url = SupabaseConfig.SUPABASE_URL
                        + "/rest/v1/members?id=eq."
                        + URLEncoder.encode(editingMemberId, "UTF-8")
                        + "&club_id=eq."
                        + URLEncoder.encode(currentClubId, "UTF-8");

                String response = request(
                        url,
                        "PATCH",
                        member.toString(),
                        token
                );

                // Verify that Supabase actually updated a row
                JSONArray updatedRows = new JSONArray(response);

                if (updatedRows.length() == 0) {
                    throw new Exception(
                            "Zero rows updated. Check member ID and Supabase RLS UPDATE policy."
                    );
                }

                runOnUiThread(() -> {

                    btnUpdateMember.setEnabled(true);

                    Toast.makeText(
                            EditMemberActivity.this,
                            "Member updated successfully!",
                            Toast.LENGTH_LONG
                    ).show();

                    setResult(RESULT_OK);
                    finish();
                });

            } catch (Exception e) {

                e.printStackTrace();

                runOnUiThread(() -> {

                    btnUpdateMember.setEnabled(true);

                    Toast.makeText(
                            EditMemberActivity.this,
                            "Update failed: " + e.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });
            }
        });
    }


    private String convertDate(String input) throws ParseException {

        Date date = displayFormat.parse(input);

        if (date == null) {
            throw new ParseException("Invalid date", 0);
        }

        return databaseFormat.format(date);
    }

    private void loadExistingMemberPhoto() {

        if (existingPhotoPath == null
                || existingPhotoPath.trim().isEmpty()
                || existingPhotoPath.equals("null")) {
            return;
        }

        executor.execute(() -> {

            HttpURLConnection connection = null;

            try {
                String token = SessionManager.getAccessToken(this);

                if (token == null || token.isEmpty()) {
                    return;
                }

                String encodedPath = URLEncoder
                        .encode(existingPhotoPath, "UTF-8")
                        .replace("+", "%20");

                String signUrl = SupabaseConfig.SUPABASE_URL
                        + "/storage/v1/object/sign/member_photos/"
                        + encodedPath;

                URL url = new URL(signUrl);
                connection = (HttpURLConnection) url.openConnection();

                connection.setRequestMethod("POST");
                connection.setDoOutput(true);

                connection.setRequestProperty(
                        "apikey",
                        SupabaseConfig.SUPABASE_PUBLISHABLE_KEY
                );

                connection.setRequestProperty(
                        "Authorization",
                        "Bearer " + token
                );

                connection.setRequestProperty(
                        "Content-Type",
                        "application/json"
                );

                String body = "{\"expiresIn\":3600}";

                try (OutputStream output = connection.getOutputStream()) {
                    output.write(body.getBytes("UTF-8"));
                }

                int status = connection.getResponseCode();

                if (status < 200 || status >= 300) {
                    InputStream errorStream = connection.getErrorStream();
                    StringBuilder errorBody = new StringBuilder();

                    if (errorStream != null) {
                        try (BufferedReader reader = new BufferedReader(
                                new InputStreamReader(errorStream))) {
                            String line;
                            while ((line = reader.readLine()) != null) {
                                errorBody.append(line);
                            }
                        }
                    }

                    throw new Exception(
                            "Supabase error " + status + ": " + errorBody
                    );
                }

                InputStream stream = connection.getInputStream();

                StringBuilder response = new StringBuilder();

                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(stream))) {

                    String line;

                    while ((line = reader.readLine()) != null) {
                        response.append(line);
                    }
                }

                JSONObject json = new JSONObject(response.toString());

                String signedURL = json.optString("signedURL", "");

                if (signedURL.isEmpty()) {
                    throw new Exception("Signed URL not received.");
                }

                if (signedURL.startsWith("/object/")) {
                    signedURL = SupabaseConfig.SUPABASE_URL
                            + "/storage/v1" + signedURL;

                } else if (signedURL.startsWith("/storage/v1/")) {
                    signedURL = SupabaseConfig.SUPABASE_URL
                            + signedURL;
                }

                URL imageUrl = new URL(signedURL);

                HttpURLConnection imageConnection =
                        (HttpURLConnection) imageUrl.openConnection();

                imageConnection.setConnectTimeout(15000);
                imageConnection.setReadTimeout(15000);

                Bitmap bitmap;

                int imageStatus = imageConnection.getResponseCode();

                if (imageStatus < 200 || imageStatus >= 300) {

                    InputStream errorStream = imageConnection.getErrorStream();
                    StringBuilder errorBody = new StringBuilder();

                    if (errorStream != null) {
                        try (BufferedReader reader = new BufferedReader(
                                new InputStreamReader(errorStream))) {

                            String line;
                            while ((line = reader.readLine()) != null) {
                                errorBody.append(line);
                            }
                        }
                    }

                    throw new Exception(
                            "Image HTTP " + imageStatus + ": " + errorBody
                    );
                }

                try (InputStream imageStream = imageConnection.getInputStream()) {
                    bitmap = BitmapFactory.decodeStream(imageStream);
                } finally {
                    imageConnection.disconnect();
                }

                if (bitmap != null) {
                    runOnUiThread(() -> {
                        imgMemberPhoto.setImageBitmap(bitmap);
                        imgMemberPhoto.setPadding(0, 0, 0, 0);
                        imgMemberPhoto.setScaleType(
                                ImageView.ScaleType.CENTER_CROP
                        );
                    });
                }

             } catch (Exception e) {
            android.util.Log.e("EDIT_MEMBER_PHOTO",
                    "Photo loading failed", e);

            runOnUiThread(() -> Toast.makeText(
                    EditMemberActivity.this,
                    e.getMessage(),
                    Toast.LENGTH_LONG
            ).show());
            } finally {
                if (connection != null) {
                    connection.disconnect();
                }
            }
        });
    }

    private static class CoachItem {
        final String id;
        final String name;

        CoachItem(String id, String name) {
            this.id = id;
            this.name = name;
        }

        @Override
        public String toString() {
            return name;
        }
    }
}

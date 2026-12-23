
package com.example.fitness_club;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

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

import android.net.Uri;
import android.widget.ImageView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.UUID;

public class AddMemberActivity extends AppCompatActivity {

    private boolean isEditMode = false;
    private String editingMemberId = "";
    private JSONObject editingMemberData;

    private ImageView imgMemberPhoto;
    private Button btnChooseMemberPhoto;

    private Uri selectedPhotoUri = null;

    private ActivityResultLauncher<PickVisualMediaRequest> photoPickerLauncher;
    private EditText edtMemberName, edtMemberEmail, edtMemberPhone;
    private EditText edtMemberGender, edtMemberDob, edtMemberAddress;
    private EditText edtEmergencyName, edtEmergencyContact;
    private EditText edtHealthNotes;
    private EditText edtMembershipPlan, edtJoiningDate, edtExpiryDate;

    private Spinner spinnerAssignedCoach;
    private Spinner spinnerWorkoutClass, spinnerFitnessGoal;

    private Button btnSaveMember;
    private TextView btnBack;

    private final SimpleDateFormat displayFormat =
            new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());

    private final SimpleDateFormat databaseFormat =
            new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();

    private final List<CoachItem> coachList = new ArrayList<>();

    private String currentClubId = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_member);

        photoPickerLauncher = registerForActivityResult(
                new ActivityResultContracts.PickVisualMedia(),
                uri -> {
                    if (uri != null) {
                        selectedPhotoUri = uri;

                        imgMemberPhoto.setImageURI(uri);

                        imgMemberPhoto.setPadding(0, 0, 0, 0);
                        imgMemberPhoto.setScaleType(ImageView.ScaleType.CENTER_CROP);
                    }
                }
        );

        initializeViews();



        isEditMode = getIntent().getBooleanExtra("EDIT_MEMBER", false);

        if (isEditMode) {
            try {
                editingMemberData = new JSONObject(
                        getIntent().getStringExtra("MEMBER_DATA")
                );

                editingMemberId = editingMemberData.optString("id", "");

                btnSaveMember.setText("Update Member");

            } catch (Exception e) {
                Toast.makeText(
                        this,
                        "Unable to load member details.",
                        Toast.LENGTH_LONG
                ).show();
                finish();
                return;
            }
        }

        setupSpinners();
        setupDatePickers();
        setupClickListeners();

        displayFormat.setLenient(false);
        databaseFormat.setLenient(false);

        loadCoaches();
    }

    private void initializeViews() {

        btnBack = findViewById(R.id.btnBack);
        btnSaveMember = findViewById(R.id.btnSaveMember);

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

    private void populateEditForm() {

        if (!isEditMode || editingMemberData == null) return;

        try {
            edtMemberName.setText(
                    editingMemberData.optString("member_name", ""));

            edtMemberEmail.setText(
                    editingMemberData.optString("email", ""));

            edtMemberPhone.setText(
                    editingMemberData.optString("phone", ""));

            edtMemberGender.setText(
                    editingMemberData.optString("gender", ""));

            edtMemberAddress.setText(
                    editingMemberData.optString("address", ""));

            edtEmergencyName.setText(
                    editingMemberData.optString("emergency_contact_name", ""));

            edtEmergencyContact.setText(
                    editingMemberData.optString("emergency_contact_phone", ""));

            edtHealthNotes.setText(
                    editingMemberData.optString("health_notes", ""));

            edtMembershipPlan.setText(
                    editingMemberData.optString("membership_plan", ""));

            edtJoiningDate.setText(
                    convertDatabaseDateToDisplay(
                            editingMemberData.optString("joining_date", "")));

            edtExpiryDate.setText(
                    convertDatabaseDateToDisplay(
                            editingMemberData.optString("expiry_date", "")));

            edtMemberDob.setText(
                    convertDatabaseDateToDisplay(
                            editingMemberData.optString("date_of_birth", "")));

            selectSpinnerItem(
                    spinnerWorkoutClass,
                    editingMemberData.optString("workout_class", ""));

            selectSpinnerItem(
                    spinnerFitnessGoal,
                    editingMemberData.optString("fitness_goal", ""));

            // Select the previously assigned coach
            String coachId = editingMemberData.optString("coach_id", "");

            for (int i = 0; i < coachList.size(); i++) {
                if (coachList.get(i).id.equals(coachId)) {
                    spinnerAssignedCoach.setSelection(i);
                    break;
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this,
                    "Unable to prefill member details.",
                    Toast.LENGTH_SHORT).show();
        }
    }

    private String convertDatabaseDateToDisplay(String date) {
        if (date == null || date.isEmpty() || date.equals("null")) {
            return "";
        }

        try {
            Date parsedDate = databaseFormat.parse(date);
            return parsedDate == null ? "" : displayFormat.format(parsedDate);
        } catch (ParseException e) {
            return "";
        }
    }

    private void selectSpinnerItem(Spinner spinner, String value) {
        if (value == null || value.isEmpty()) return;

        for (int i = 0; i < spinner.getCount(); i++) {
            if (spinner.getItemAtPosition(i).toString().equalsIgnoreCase(value)) {
                spinner.setSelection(i);
                return;
            }
        }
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

        setSpinnerAdapter(
                spinnerAssignedCoach,
                new String[]{"Loading coaches..."}
        );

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
                (view, year, month, dayOfMonth) -> {

                    String selectedDate = String.format(
                            Locale.getDefault(),
                            "%02d/%02d/%04d",
                            dayOfMonth,
                            month + 1,
                            year
                    );

                    editText.setText(selectedDate);
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
        );

        if (isDob) {
            dialog.getDatePicker().setMaxDate(
                    System.currentTimeMillis()
            );
        }

        dialog.show();
    }

    private void setupClickListeners() {

        btnBack.setOnClickListener(v -> finish());

        btnSaveMember.setOnClickListener(v ->
                validateMemberDetails()
        );

        btnChooseMemberPhoto.setOnClickListener(v -> {
            photoPickerLauncher.launch(
                    new PickVisualMediaRequest.Builder()
                            .setMediaType(
                                    ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE
                            )
                            .build()
            );
        });
    }

    // ---------------- LOAD COACHES ----------------

    private void loadCoaches() {

        executor.execute(() -> {

            try {

                String accessToken =
                        SessionManager.getAccessToken(this);

                if (accessToken == null || accessToken.isEmpty()) {
                    showToast("Session expired. Please log in again.");
                    return;
                }

                String userId = getAuthenticatedUserId(accessToken);

                if (userId == null) {
                    showToast("Unable to identify logged-in user.");
                    return;
                }

                currentClubId = getOwnerClubId(userId, accessToken);

                if (currentClubId == null) {
                    showToast("No club found for this account.");
                    return;
                }

                String query =
                        SupabaseConfig.SUPABASE_URL
                                + "/rest/v1/coaches?club_id=eq."
                                + URLEncoder.encode(currentClubId, "UTF-8")
                                + "&select=id,coach_name,is_active"
                                + "&is_active=eq.true"
                                + "&order=coach_name.asc";

                String response = request(
                        query,
                        "GET",
                        null,
                        accessToken
                );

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

                    ArrayAdapter<CoachItem> adapter =
                            new ArrayAdapter<>(
                                    AddMemberActivity.this,
                                    android.R.layout.simple_spinner_item,
                                    coachList
                            );

                    adapter.setDropDownViewResource(
                            android.R.layout.simple_spinner_dropdown_item
                    );

                    spinnerAssignedCoach.setAdapter(adapter);

                    if (isEditMode) {
                        populateEditForm();
                    }

                    if (loadedCoaches.isEmpty()) {
                        Toast.makeText(
                                this,
                                "No active coaches found. You can still add a member.",
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });

            } catch (Exception e) {
                showToast("Unable to load coaches: " + e.getMessage());
            }
        });
    }

    private String getAuthenticatedUserId(String token)
            throws Exception {

        String response = request(
                SupabaseConfig.SUPABASE_URL + "/auth/v1/user",
                "GET",
                null,
                token
        );

        JSONObject user = new JSONObject(response);

        return user.optString("id", null);
    }

    private String getOwnerClubId(String userId, String token)
            throws Exception {

        String query =
                SupabaseConfig.SUPABASE_URL
                        + "/rest/v1/club_users?user_id=eq."
                        + URLEncoder.encode(userId, "UTF-8")
                        + "&role=eq.owner&select=club_id&limit=1";

        String response = request(
                query,
                "GET",
                null,
                token
        );

        JSONArray array = new JSONArray(response);

        if (array.length() == 0) {
            return null;
        }

        return array.getJSONObject(0).getString("club_id");
    }

    // ---------------- VALIDATION ----------------

    private void validateMemberDetails() {

        String name = getText(edtMemberName);
        String email = getText(edtMemberEmail);
        String phone = getText(edtMemberPhone);
        String emergencyPhone = getText(edtEmergencyContact);

        String membershipPlan = getText(edtMembershipPlan);
        String joiningDate = getText(edtJoiningDate);
        String expiryDate = getText(edtExpiryDate);

        if (name.isEmpty()) {
            edtMemberName.setError("Please enter member name");
            edtMemberName.requestFocus();
            return;
        }

        if (!name.matches("^[\\p{L} .'-]+$")) {
            edtMemberName.setError("Enter a valid name");
            edtMemberName.requestFocus();
            return;
        }

        if (!email.isEmpty() &&
                !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            edtMemberEmail.setError("Enter a valid email address");
            edtMemberEmail.requestFocus();
            return;
        }

        if (!phone.matches("^[0-9]{10}$")) {
            edtMemberPhone.setError("Enter a valid 10-digit mobile number");
            edtMemberPhone.requestFocus();
            return;
        }

        if (!emergencyPhone.isEmpty() &&
                !emergencyPhone.matches("^[0-9]{10}$")) {
            edtEmergencyContact.setError(
                    "Enter a valid 10-digit emergency number"
            );
            edtEmergencyContact.requestFocus();
            return;
        }

        if (membershipPlan.isEmpty()) {
            edtMembershipPlan.setError("Please enter membership plan");
            edtMembershipPlan.requestFocus();
            return;
        }

        if (joiningDate.isEmpty()) {
            edtJoiningDate.setError("Select joining date");
            return;
        }

        if (expiryDate.isEmpty()) {
            edtExpiryDate.setError("Select expiry date");
            return;
        }

        if (!isValidDate(joiningDate) || !isValidDate(expiryDate)) {
            showToast("Please select valid membership dates");
            return;
        }

        if (!isExpiryAfterJoining(joiningDate, expiryDate)) {
            edtExpiryDate.setError(
                    "Expiry date must be after joining date"
            );
            edtExpiryDate.requestFocus();
            return;
        }

        if (spinnerWorkoutClass.getSelectedItemPosition() == 0) {
            showToast("Please select a workout class");
            return;
        }

        if (spinnerFitnessGoal.getSelectedItemPosition() == 0) {
            showToast("Please select a fitness goal");
            return;
        }

        if (currentClubId.isEmpty()) {
            showToast("Club details are still loading. Please try again.");
            return;
        }

        saveMemberToSupabase();
    }


    //---upload photos of member---//
    private String uploadMemberPhoto(String token) throws Exception {

        if (selectedPhotoUri == null) {
            return null;
        }

        String fileName = UUID.randomUUID() + ".jpg";

        InputStream inputStream =
                getContentResolver().openInputStream(selectedPhotoUri);

        if (inputStream == null) {
            throw new Exception("Unable to read selected photo.");
        }

        ByteArrayOutputStream buffer = new ByteArrayOutputStream();

        byte[] data = new byte[8192];
        int bytesRead;

        try (InputStream input = inputStream) {
            while ((bytesRead = input.read(data)) != -1) {
                buffer.write(data, 0, bytesRead);
            }
        }

        byte[] imageBytes = buffer.toByteArray();

        String uploadUrl = SupabaseConfig.SUPABASE_URL
                + "/storage/v1/object/member_photos/"
                + fileName;

        HttpURLConnection connection = null;

        try {
            URL url = new URL(uploadUrl);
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
                    "image/jpeg"
            );

            connection.setRequestProperty(
                    "x-upsert",
                    "false"
            );

            try (OutputStream output = connection.getOutputStream()) {
                output.write(imageBytes);
            }

            int status = connection.getResponseCode();

            if (status < 200 || status >= 300) {
                InputStream error = connection.getErrorStream();
                StringBuilder message = new StringBuilder();

                if (error != null) {
                    try (BufferedReader reader =
                                 new BufferedReader(new InputStreamReader(error))) {
                        String line;
                        while ((line = reader.readLine()) != null) {
                            message.append(line);
                        }
                    }
                }

                throw new Exception("Photo upload failed: " + message);
            }

            return fileName;

        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    // ---------------- SAVE MEMBER ----------------


    private void saveMemberToSupabase() {

        btnSaveMember.setEnabled(false);

        JSONObject member = new JSONObject();

        try {
            // Basic member details
            member.put("club_id", currentClubId);
            member.put("member_name", getText(edtMemberName));
            member.put("phone", getText(edtMemberPhone));
            member.put("membership_plan", getText(edtMembershipPlan));
            member.put("joining_date", convertDate(getText(edtJoiningDate)));
            member.put("expiry_date", convertDate(getText(edtExpiryDate)));

            // Optional personal details
            putIfNotEmpty(member, "email", getText(edtMemberEmail));
            putIfNotEmpty(member, "gender", getText(edtMemberGender));
            putIfNotEmpty(member, "address", getText(edtMemberAddress));
            putIfNotEmpty(member, "emergency_contact_name",
                    getText(edtEmergencyName));
            putIfNotEmpty(member, "emergency_contact_phone",
                    getText(edtEmergencyContact));
            putIfNotEmpty(member, "health_notes",
                    getText(edtHealthNotes));

            // Date of birth
            String dob = getText(edtMemberDob);

            if (!dob.isEmpty()) {
                member.put("date_of_birth", convertDate(dob));
            }

            // Assigned coach
            CoachItem selectedCoach =
                    (CoachItem) spinnerAssignedCoach.getSelectedItem();

            if (selectedCoach != null && !selectedCoach.id.isEmpty()) {
                member.put("coach_id", selectedCoach.id);
            } else {
                member.put("coach_id", JSONObject.NULL);
            }

            // Workout and fitness details
            member.put(
                    "workout_class",
                    spinnerWorkoutClass.getSelectedItem().toString()
            );

            member.put(
                    "fitness_goal",
                    spinnerFitnessGoal.getSelectedItem().toString()
            );

        } catch (Exception e) {

            btnSaveMember.setEnabled(true);

            Toast.makeText(
                    this,
                    "Unable to prepare member details: " + e.getMessage(),
                    Toast.LENGTH_LONG
            ).show();

            return;
        }

        executor.execute(() -> {

            try {

                String token = SessionManager.getAccessToken(this);

                if (token == null || token.isEmpty()) {
                    throw new Exception("Session expired. Please log in again.");
                }

                // Validate edit member ID
                if (isEditMode &&
                        (editingMemberId == null || editingMemberId.trim().isEmpty())) {
                    throw new Exception("Member ID is missing.");
                }

                // Upload new photo only if user selected one
                if (selectedPhotoUri != null) {

                    String photoPath = uploadMemberPhoto(token);

                    if (photoPath != null) {
                        member.put("photo_path", photoPath);
                    }
                }

                String requestUrl;
                String requestMethod;

                if (isEditMode) {

                    requestUrl = SupabaseConfig.SUPABASE_URL
                            + "/rest/v1/members?id=eq."
                            + URLEncoder.encode(editingMemberId, "UTF-8");

                    requestMethod = "PATCH";

                } else {

                    requestUrl = SupabaseConfig.SUPABASE_URL
                            + "/rest/v1/members";

                    requestMethod = "POST";
                }

                // Send request to Supabase
                String response = request(
                        requestUrl,
                        requestMethod,
                        member.toString(),
                        token
                );

                // Verify that Supabase actually returned an affected row
                JSONArray updatedRows = new JSONArray(response);

                if (updatedRows.length() == 0) {
                    throw new Exception(
                            "Supabase did not update any member. Check member ID and RLS UPDATE policy."
                    );
                }

                runOnUiThread(() -> {

                    btnSaveMember.setEnabled(true);

                    Toast.makeText(
                            AddMemberActivity.this,
                            isEditMode
                                    ? "Member updated successfully!"
                                    : "Member added successfully!",
                            Toast.LENGTH_LONG
                    ).show();

                    setResult(RESULT_OK);
                    finish();
                });

            } catch (Exception e) {

                e.printStackTrace();

                runOnUiThread(() -> {

                    btnSaveMember.setEnabled(true);

                    Toast.makeText(
                            AddMemberActivity.this,
                            "Save failed: " + e.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });
            }
        });
    }


    private void putIfNotEmpty(
            JSONObject object,
            String key,
            String value
    ) throws Exception {

        if (!value.isEmpty()) {
            object.put(key, value);
        }
    }

    // ---------------- HTTP REQUEST ----------------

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
                    "Content-Type",
                    "application/json"
            );

            connection.setRequestProperty(
                    "Accept-Profile", "public"
            );

            connection.setRequestProperty(
                    "Content-Profile", "public"
            );

            connection.setRequestProperty(
                    "Accept",
                    "application/json"
            );

            if ("POST".equals(method) || "PATCH".equals(method)) {

                connection.setDoOutput(true);

                connection.setRequestProperty(
                        "Prefer",
                        "return=representation"
                );

                try (OutputStream output =
                             connection.getOutputStream()) {

                    output.write(body.getBytes("UTF-8"));
                }
            }

            int status = connection.getResponseCode();

            InputStream stream =
                    status >= 200 && status < 300
                            ? connection.getInputStream()
                            : connection.getErrorStream();

            StringBuilder result = new StringBuilder();

            if (stream != null) {

                try (BufferedReader reader =
                             new BufferedReader(
                                     new InputStreamReader(stream))) {

                    String line;

                    while ((line = reader.readLine()) != null) {
                        result.append(line);
                    }
                }
            }

            if (status < 200 || status >= 300) {
                throw new Exception(
                        "HTTP " + status + ": " + result
                );
            }

            return result.toString();

        } finally {

            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    // ---------------- DATE HELPERS ----------------

    private String convertDate(String input) throws ParseException {

        Date date = displayFormat.parse(input);

        if (date == null) {
            throw new ParseException("Invalid date", 0);
        }

        return databaseFormat.format(date);
    }

    private boolean isValidDate(String date) {

        try {
            displayFormat.parse(date);
            return true;
        } catch (ParseException e) {
            return false;
        }
    }

    private boolean isExpiryAfterJoining(
            String joiningDate,
            String expiryDate
    ) {

        try {

            Date joining = displayFormat.parse(joiningDate);
            Date expiry = displayFormat.parse(expiryDate);

            return joining != null &&
                    expiry != null &&
                    expiry.after(joining);

        } catch (ParseException e) {
            return false;
        }
    }

    private String getText(EditText editText) {
        return editText.getText().toString().trim();
    }

    private void showToast(String message) {

        runOnUiThread(() -> Toast.makeText(
                AddMemberActivity.this,
                message,
                Toast.LENGTH_LONG
        ).show());
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Do not shut down the executor here while a request is running.
    }

    // ---------------- COACH MODEL ----------------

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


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

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class AddMemberActivity extends AppCompatActivity {

    private EditText edtMemberName, edtMemberEmail, edtMemberPhone;
    private EditText edtMemberGender, edtMemberDob, edtMemberAddress;
    private EditText edtEmergencyName, edtEmergencyContact;
    private EditText edtHealthNotes;
    private EditText edtMembershipPlan, edtJoiningDate, edtExpiryDate;

    private Spinner spinnerAssignedCoach;
    private Spinner spinnerWorkoutClass, spinnerFitnessGoal;

    private Button btnSaveMember;
    private TextView btnBack;

    private final SimpleDateFormat dateFormat =
            new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_member);

        initializeViews();
        setupSpinners();
        setupDatePickers();
        setupClickListeners();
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

        // Temporary coach option.
        // We will load actual coaches from Supabase later.
        String[] coaches = {
                "Select Coach"
        };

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

        setSpinnerAdapter(spinnerAssignedCoach, coaches);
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
                showDatePicker(edtMemberDob, true)
        );

        edtJoiningDate.setOnClickListener(v ->
                showDatePicker(edtJoiningDate, false)
        );

        edtExpiryDate.setOnClickListener(v ->
                showDatePicker(edtExpiryDate, false)
        );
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

        btnSaveMember.setOnClickListener(v -> validateMemberDetails());
    }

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
            Toast.makeText(
                    this,
                    "Please select valid membership dates",
                    Toast.LENGTH_SHORT
            ).show();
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
            Toast.makeText(
                    this,
                    "Please select a workout class",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        if (spinnerFitnessGoal.getSelectedItemPosition() == 0) {
            Toast.makeText(
                    this,
                    "Please select a fitness goal",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        // Details are validated.
        // Supabase database saving will be added in the next step.

        Toast.makeText(
                this,
                "Member details validated successfully!",
                Toast.LENGTH_LONG
        ).show();
    }

    private String getText(EditText editText) {
        return editText.getText().toString().trim();
    }

    private boolean isValidDate(String date) {

        dateFormat.setLenient(false);

        try {
            dateFormat.parse(date);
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
            Date joining = dateFormat.parse(joiningDate);
            Date expiry = dateFormat.parse(expiryDate);

            return joining != null &&
                    expiry != null &&
                    expiry.after(joining);

        } catch (ParseException e) {
            return false;
        }
    }
}

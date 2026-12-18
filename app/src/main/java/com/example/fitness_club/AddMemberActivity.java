
package com.example.fitness_club;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

public class AddMemberActivity extends AppCompatActivity {

    private EditText edtMemberName, edtMemberEmail, edtMemberPhone;
    private EditText edtMemberGender, edtMemberDob;
    private EditText edtMembershipPlan, edtJoiningDate;
    private EditText edtExpiryDate, edtEmergencyContact;

    private Button btnSaveMember;
    private TextView btnBack;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_member);

        initializeViews();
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

        edtMembershipPlan = findViewById(R.id.edtMembershipPlan);
        edtJoiningDate = findViewById(R.id.edtJoiningDate);
        edtExpiryDate = findViewById(R.id.edtExpiryDate);

        edtEmergencyContact = findViewById(R.id.edtEmergencyContact);
    }

    private void setupClickListeners() {

        btnBack.setOnClickListener(v -> finish());

        btnSaveMember.setOnClickListener(v -> validateMember());
    }

    private void setupDatePickers() {

        edtMemberDob.setOnClickListener(v ->
                showDatePicker(edtMemberDob));

        edtJoiningDate.setOnClickListener(v ->
                showDatePicker(edtJoiningDate));

        edtExpiryDate.setOnClickListener(v ->
                showDatePicker(edtExpiryDate));

        edtMemberDob.setFocusable(false);
        edtJoiningDate.setFocusable(false);
        edtExpiryDate.setFocusable(false);
    }

    private void showDatePicker(EditText editText) {

        Calendar calendar = Calendar.getInstance();

        DatePickerDialog dialog = new DatePickerDialog(
                this,
                (view, year, month, dayOfMonth) -> {

                    Calendar selectedDate = Calendar.getInstance();
                    selectedDate.set(year, month, dayOfMonth);

                    SimpleDateFormat sdf =
                            new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());

                    editText.setText(sdf.format(selectedDate.getTime()));
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
        );

        dialog.show();
    }

    private void validateMember() {

        String name = edtMemberName.getText().toString().trim();
        String email = edtMemberEmail.getText().toString().trim();
        String phone = edtMemberPhone.getText().toString().trim();
        String gender = edtMemberGender.getText().toString().trim();
        String dob = edtMemberDob.getText().toString().trim();

        String plan = edtMembershipPlan.getText().toString().trim();
        String joiningDate = edtJoiningDate.getText().toString().trim();
        String expiryDate = edtExpiryDate.getText().toString().trim();

        String emergencyContact =
                edtEmergencyContact.getText().toString().trim();

        if (name.isEmpty()) {
            edtMemberName.setError("Enter member name");
            edtMemberName.requestFocus();
            return;
        }

        if (email.isEmpty() ||
                !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            edtMemberEmail.setError("Enter a valid email address");
            edtMemberEmail.requestFocus();
            return;
        }

        if (!phone.matches("[0-9]{10}")) {
            edtMemberPhone.setError("Enter a valid 10-digit mobile number");
            edtMemberPhone.requestFocus();
            return;
        }

        if (gender.isEmpty()) {
            edtMemberGender.setError("Enter gender");
            edtMemberGender.requestFocus();
            return;
        }

        if (!gender.equalsIgnoreCase("Male")
                && !gender.equalsIgnoreCase("Female")
                && !gender.equalsIgnoreCase("Other")) {
            edtMemberGender.setError("Enter Male, Female or Other");
            edtMemberGender.requestFocus();
            return;
        }

        if (dob.isEmpty()) {
            edtMemberDob.setError("Select date of birth");
            return;
        }

        if (plan.isEmpty()) {
            edtMembershipPlan.setError("Enter membership plan");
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

        if (!emergencyContact.isEmpty()
                && !emergencyContact.matches("[0-9]{10}")) {
            edtEmergencyContact.setError(
                    "Enter a valid 10-digit emergency number");
            edtEmergencyContact.requestFocus();
            return;
        }

        // All fields have passed basic validation.
        Toast.makeText(
                this,
                "Member details validated successfully!",
                Toast.LENGTH_LONG
        ).show();

        // Supabase database integration will be added next.
    }
}

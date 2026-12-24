
package com.example.fitness_club;

import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import android.app.AlertDialog;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.cardview.widget.CardView;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.navigation.NavigationView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import android.text.Editable;
import android.text.TextWatcher;

public class DashboardActivity extends AppCompatActivity {

    DrawerLayout drawerLayout;
    NavigationView navigationView;
    TextView txtMenu;

    FrameLayout contentContainer;
    View homeScrollView;

    LinearLayout navHome, navMembers, navAttendance,
            navReports, navSettings;

    int selectedGreen;
    int normalGrey;

    private ExecutorService executor =
            Executors.newSingleThreadExecutor();

    private ActivityResultLauncher<Intent> editMemberLauncher;

    private RecyclerView recyclerCoaches;
    private CoachAdapter coachAdapter;
    private TextView txtTotalCoaches;
    private View layoutEmptyCoaches;
    private EditText edtSearchCoach;
    // MEMBERS SCREEN
    private RecyclerView recyclerMembers;
    private MemberAdapter memberAdapter;
    private TextView txtMemberCount;
    private View layoutEmptyMembers;
    private EditText edtSearchMember;

    private final List<JSONObject> allMembers = new ArrayList<>();
    private final List<JSONObject> displayedMembers = new ArrayList<>();

    private boolean membersScreenOpen = false;
    private boolean loadingMembers = false;

    private final List<JSONObject> allCoaches = new ArrayList<>();

    private String currentClubId;
    private boolean coachesScreenOpen = false;
    private boolean loadingCoaches = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);


        editMemberLauncher = registerForActivityResult(
                new androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK) {
                        loadingMembers = false;
                        showMembersScreen();
                    }
                }
        );

        setContentView(R.layout.activity_dashboard);

        selectedGreen = getColor(R.color.primary_green);
        normalGrey = getColor(R.color.secondary_text);

        contentContainer = findViewById(R.id.contentContainer);
        homeScrollView = findViewById(R.id.homeScrollView);

        drawerLayout = findViewById(R.id.drawerLayout);
        navigationView = findViewById(R.id.navigationView);
        txtMenu = findViewById(R.id.txtMenu);

        txtMenu.setOnClickListener(v ->
                drawerLayout.openDrawer(navigationView));

        navHome = findViewById(R.id.navHome);
        navMembers = findViewById(R.id.navMembers);
        navAttendance = findViewById(R.id.navAttendance);
        navReports = findViewById(R.id.navReports);
        navSettings = findViewById(R.id.navSettings);

        navHome.setOnClickListener(v -> showHome());
        navMembers.setOnClickListener(v -> showMembersScreen());
        navAttendance.setOnClickListener(v -> showSection("Attendance"));
        navReports.setOnClickListener(v -> showSection("Reports"));
        navSettings.setOnClickListener(v -> showSection("Settings"));

        showHome();

        CardView cardAddMember = findViewById(R.id.cardAddMember);
        CardView cardManageCoaches = findViewById(R.id.cardManageCoaches);
        CardView cardAttendance = findViewById(R.id.cardAttendance);
        CardView cardWorkoutPlans = findViewById(R.id.cardWorkoutPlans);

        cardAddMember.setOnClickListener(v ->
                startActivity(new Intent(this, AddMemberActivity.class)));

        cardManageCoaches.setOnClickListener(v -> showCoachesScreen());

        cardAttendance.setOnClickListener(v ->
                showSection("Attendance"));

        cardWorkoutPlans.setOnClickListener(v ->
                showSection("Workout Plans"));

        TextView txtViewSchedule = findViewById(R.id.txtViewSchedule);
        txtViewSchedule.setOnClickListener(v ->
                showSection("Class Schedule"));

        TextView txtViewAllActivity =
                findViewById(R.id.txtViewAllActivity);

        txtViewAllActivity.setOnClickListener(v ->
                showSection("Recent Activity"));

        navigationView.setNavigationItemSelectedListener(item -> {

            int id = item.getItemId();

            if (id == R.id.menu_club_profile) {
                showSection("Club Profile");

            } else if (id == R.id.menu_membership_plans) {
                showSection("Membership Plans");

            } else if (id == R.id.menu_payments) {
                showSection("Payments & Transactions");

            } else if (id == R.id.menu_class_schedule) {
                showSection("Class Schedule");

            } else if (id == R.id.menu_notifications) {
                showSection("Notifications");

            } else if (id == R.id.menu_theme) {
                showThemeDialog();

            } else if (id == R.id.menu_help) {
                showSection("Help & Support");

            } else if (id == R.id.menu_logout) {
                logout();
            }

            drawerLayout.closeDrawer(navigationView);
            return true;
        });
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (coachesScreenOpen && !loadingCoaches) {
            loadCoaches();
        }

        if (membersScreenOpen && !loadingMembers) {
            loadMembers();
        }
    }

    private void showHome() {

        coachesScreenOpen = false;
        membersScreenOpen = false;

        while (contentContainer.getChildCount() > 1) {
            contentContainer.removeViewAt(1);
        }

        homeScrollView.setVisibility(View.VISIBLE);
        updateBottomNavigation(navHome);
    }

    private void showSection(String title) {

        coachesScreenOpen = false;
        membersScreenOpen = false;

        homeScrollView.setVisibility(View.GONE);

        while (contentContainer.getChildCount() > 1) {
            contentContainer.removeViewAt(1);
        }

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setGravity(Gravity.CENTER);
        page.setPadding(24, 24, 24, 24);
        page.setBackgroundColor(getColor(R.color.screen_bg));

        TextView heading = new TextView(this);
        heading.setText(title);
        heading.setTextSize(25);
        heading.setTextColor(getColor(R.color.main_text));
        heading.setGravity(Gravity.CENTER);
        heading.setTypeface(null, android.graphics.Typeface.BOLD);

        TextView description = new TextView(this);
        description.setText(title + " screen\n\nYour " +
                title + " section will be designed here.");
        description.setTextSize(15);
        description.setTextColor(getColor(R.color.secondary_text));
        description.setGravity(Gravity.CENTER);
        description.setPadding(0, 20, 0, 0);

        page.addView(heading);
        page.addView(description);

        FrameLayout.LayoutParams params =
                new FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.MATCH_PARENT
                );

        contentContainer.addView(page, params);

        if (title.equals("Members")) {
            updateBottomNavigation(navMembers);
        } else if (title.equals("Attendance")) {
            updateBottomNavigation(navAttendance);
        } else if (title.equals("Reports")) {
            updateBottomNavigation(navReports);
        } else if (title.equals("Settings")) {
            updateBottomNavigation(navSettings);
        } else {
            updateBottomNavigation(null);
        }
    }

    private void updateBottomNavigation(LinearLayout selected) {

        LinearLayout[] navigationItems = {
                navHome, navMembers, navAttendance,
                navReports, navSettings
        };

        for (LinearLayout item : navigationItems) {

            if (item == null) continue;

            boolean isSelected = item == selected;

            for (int i = 0; i < item.getChildCount(); i++) {

                View child = item.getChildAt(i);

                if (child instanceof TextView) {
                    ((TextView) child).setTextColor(
                            isSelected ? selectedGreen : normalGrey
                    );
                }
            }
        }
    }

    // COACHES SCREEN

    private void showCoachesScreen() {

        coachesScreenOpen = true;
        homeScrollView.setVisibility(View.GONE);
        updateBottomNavigation(null);

        while (contentContainer.getChildCount() > 1) {
            contentContainer.removeViewAt(1);
        }

        View coachesView = getLayoutInflater().inflate(
                R.layout.fragment_coaches,
                contentContainer,
                false
        );

        contentContainer.addView(coachesView);

        recyclerCoaches =
                coachesView.findViewById(R.id.recyclerCoaches);

        txtTotalCoaches =
                coachesView.findViewById(R.id.txtTotalCoaches);

        layoutEmptyCoaches =
                coachesView.findViewById(R.id.layoutEmptyCoaches);

        edtSearchCoach =
                coachesView.findViewById(R.id.edtSearchCoach);

        Button btnAddCoach =
                coachesView.findViewById(R.id.btnAddCoach);

        recyclerCoaches.setLayoutManager(
                new LinearLayoutManager(this)
        );

        coachAdapter = new CoachAdapter();
        recyclerCoaches.setAdapter(coachAdapter);

        btnAddCoach.setOnClickListener(v -> {

            Intent intent = new Intent(
                    DashboardActivity.this,
                    AddCoachActivity.class
            );

            startActivity(intent);
        });

        edtSearchCoach.addTextChangedListener(new TextWatcher() {

            @Override
            public void beforeTextChanged(
                    CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(
                    CharSequence s, int start, int before, int count) {

                filterCoaches(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        loadCoaches();
    }

    // MEMBERS SCREEN

    private void showMembersScreen() {

        membersScreenOpen = true;
        coachesScreenOpen = false;

        homeScrollView.setVisibility(View.GONE);
        updateBottomNavigation(navMembers);

        while (contentContainer.getChildCount() > 1) {
            contentContainer.removeViewAt(1);
        }

        View membersView = getLayoutInflater().inflate(
                R.layout.fragment_members,
                contentContainer,
                false
        );

        contentContainer.addView(membersView);

        recyclerMembers = membersView.findViewById(R.id.recyclerMembers);
        txtMemberCount = membersView.findViewById(R.id.txtMemberCount);
        layoutEmptyMembers = membersView.findViewById(R.id.layoutEmptyMembers);
        edtSearchMember = membersView.findViewById(R.id.edtSearchMember);

        Button btnAddMember = membersView.findViewById(R.id.btnAddMember);

        recyclerMembers.setLayoutManager(
                new LinearLayoutManager(this)
        );

        recyclerMembers.setNestedScrollingEnabled(false);
        recyclerMembers.setHasFixedSize(false);
        recyclerMembers.setOverScrollMode(View.OVER_SCROLL_NEVER);

        displayedMembers.clear();

        memberAdapter = new MemberAdapter(
                displayedMembers,
                member -> showMemberDetails(member)
        );
        recyclerMembers.setAdapter(memberAdapter);

        btnAddMember.setOnClickListener(v -> {
            Intent intent = new Intent(
                    DashboardActivity.this,
                    AddMemberActivity.class
            );
            startActivity(intent);
        });

        edtSearchMember.addTextChangedListener(new TextWatcher() {

            @Override
            public void beforeTextChanged(
                    CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(
                    CharSequence s, int start, int before, int count) {
                filterMembers(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        loadMembers();
    }


    private void showMemberDetails(JSONObject member) {

        membersScreenOpen = false;
        coachesScreenOpen = false;

        homeScrollView.setVisibility(View.GONE);

        updateBottomNavigation(navMembers);

        while (contentContainer.getChildCount() > 1) {
            contentContainer.removeViewAt(1);
        }

        View detailsView = getLayoutInflater().inflate(
                R.layout.fragment_member_details,
                contentContainer,
                false
        );

        contentContainer.addView(detailsView);

        // Profile information
        TextView txtInitial =
                detailsView.findViewById(R.id.txtDetailInitial);

        ImageView imgDetailMemberPhoto =
                detailsView.findViewById(R.id.imgDetailMemberPhoto);
        TextView txtName = detailsView.findViewById(R.id.txtDetailName);
        TextView txtPhone = detailsView.findViewById(R.id.txtDetailPhone);
        TextView txtStatus = detailsView.findViewById(R.id.txtDetailStatus);

        // Membership information
        TextView txtPlan = detailsView.findViewById(R.id.txtDetailPlan);
        TextView txtJoining = detailsView.findViewById(R.id.txtDetailJoiningDate);
        TextView txtExpiry = detailsView.findViewById(R.id.txtDetailExpiryDate);

        // Fitness information
        TextView txtCoach = detailsView.findViewById(R.id.txtDetailCoach);
        TextView txtWorkout = detailsView.findViewById(R.id.txtDetailWorkout);
        TextView txtGoal = detailsView.findViewById(R.id.txtDetailGoal);

        // Personal information
        TextView txtEmail = detailsView.findViewById(R.id.txtDetailEmail);
        TextView txtGender = detailsView.findViewById(R.id.txtDetailGender);
        TextView txtDob = detailsView.findViewById(R.id.txtDetailDob);
        TextView txtAddress = detailsView.findViewById(R.id.txtDetailAddress);
        TextView txtHealth = detailsView.findViewById(R.id.txtDetailHealthNotes);

        // Emergency contact
        TextView txtEmergencyName =
                detailsView.findViewById(R.id.txtDetailEmergencyName);

        TextView txtEmergencyPhone =
                detailsView.findViewById(R.id.txtDetailEmergencyPhone);

        String name = member.optString("member_name", "Unknown Member");
        String expiry = member.optString("expiry_date", "");

        txtName.setText(name);
        txtPhone.setText(member.optString("phone", "Not provided"));

        txtInitial.setText(
                name.trim().isEmpty()
                        ? "?"
                        : name.trim().substring(0, 1).toUpperCase()
        );

        String photoUrl = member.optString("photo_url", "");

        imgDetailMemberPhoto.setImageResource(R.drawable.ic_person);
        imgDetailMemberPhoto.setVisibility(View.VISIBLE);
        txtInitial.setVisibility(View.VISIBLE);

        if (!photoUrl.isEmpty() && !photoUrl.equals("null")) {

            executor.execute(() -> {

                Bitmap bitmap = null;
                HttpURLConnection connection = null;

                try {
                    URL url = new URL(photoUrl);
                    connection = (HttpURLConnection) url.openConnection();

                    connection.setConnectTimeout(15000);
                    connection.setReadTimeout(15000);
                    connection.connect();

                    if (connection.getResponseCode() == 200) {
                        try (java.io.InputStream input =
                                     connection.getInputStream()) {
                            bitmap = BitmapFactory.decodeStream(input);
                        }
                    }

                } catch (Exception e) {
                    e.printStackTrace();

                } finally {
                    if (connection != null) {
                        connection.disconnect();
                    }
                }

                Bitmap finalBitmap = bitmap;

                runOnUiThread(() -> {

                    if (detailsView.getParent() == null) return;

                    if (finalBitmap != null) {
                        imgDetailMemberPhoto.setImageBitmap(finalBitmap);
                        txtInitial.setVisibility(View.GONE);
                    }
                });
            });
        }

        txtPlan.setText(member.optString("membership_plan", "Not assigned"));
        txtJoining.setText(member.optString("joining_date", "Not provided"));
        txtExpiry.setText(expiry.isEmpty() ? "Not provided" : expiry);

        txtCoach.setText(member.optString("coach_name", "Not assigned"));
        txtWorkout.setText(member.optString("workout_class", "Not provided"));
        txtGoal.setText(member.optString("fitness_goal", "Not provided"));

        txtEmail.setText(member.optString("email", "Not provided"));
        txtGender.setText(member.optString("gender", "Not provided"));
        txtDob.setText(member.optString("date_of_birth", "Not provided"));
        txtAddress.setText(member.optString("address", "Not provided"));
        txtHealth.setText(member.optString("health_notes", "None"));

        txtEmergencyName.setText(
                "Contact Name: " +
                        member.optString("emergency_contact_name", "Not provided")
        );

        txtEmergencyPhone.setText(
                "Contact Phone: " +
                        member.optString("emergency_contact_phone", "Not provided")
        );

        // Membership status
        boolean isExpired = false;

        if (!expiry.isEmpty()) {
            try {
                java.text.SimpleDateFormat sdf =
                        new java.text.SimpleDateFormat(
                                "yyyy-MM-dd",
                                java.util.Locale.getDefault()
                        );

                java.util.Date expiryDate = sdf.parse(expiry);

                java.util.Date today = sdf.parse(
                        new java.text.SimpleDateFormat(
                                "yyyy-MM-dd",
                                java.util.Locale.getDefault()
                        ).format(new java.util.Date())
                );

                if (expiryDate != null && today != null) {
                    isExpired = expiryDate.before(today);
                }

            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        txtStatus.setText(isExpired ? "Expired" : "Active");

        // Back to Members List
        ImageView btnBack =
                detailsView.findViewById(R.id.btnBackMemberDetails);

        btnBack.setOnClickListener(v -> showMembersScreen());

        Button btnEditMember =
                detailsView.findViewById(R.id.btnEditMember);

        btnEditMember.setOnClickListener(v -> {
            Intent intent = new Intent(
                    DashboardActivity.this,
                    EditMemberActivity.class
            );

            intent.putExtra("MEMBER_DATA", member.toString());

            editMemberLauncher.launch(intent);
        });

        Button btnDeleteMember =
                detailsView.findViewById(R.id.btnDeleteMember);

        btnDeleteMember.setOnClickListener(v -> {
            String memberName = member.optString(
                    "member_name", "this member"
            );

            new AlertDialog.Builder(DashboardActivity.this)
                    .setTitle("Delete Member")
                    .setMessage(
                            "Are you sure you want to delete "
                                    + memberName + "?"
                                    + "\n\nThis action cannot be undone."
                    )
                    .setNegativeButton("Cancel", null)
                    .setPositiveButton("Delete", (dialog, which) -> {
                        deleteMember(member);
                    })
                    .show();
        });
    }


    private void loadMembers() {

        if (loadingMembers || !membersScreenOpen) return;

        String accessToken = SessionManager.getAccessToken(this);

        if (accessToken == null || accessToken.isEmpty()) {
            Toast.makeText(this,
                    "Please log in again.",
                    Toast.LENGTH_LONG).show();
            return;
        }

        loadingMembers = true;

        executor.execute(() -> {

            try {

                String userId = getAuthenticatedUserId(accessToken);

                currentClubId = getOwnerClubId(userId, accessToken);

                String encodedClubId =
                        URLEncoder.encode(currentClubId, "UTF-8");

                // Fetch members
                String memberPath = "/rest/v1/members"
                        + "?club_id=eq." + encodedClubId
                        + "&select=id,member_name,email,phone,membership_plan,"
                        + "joining_date,expiry_date,coach_id,workout_class,"
                        + "fitness_goal,photo_path"
                        + "&order=created_at.desc";

                JSONArray memberResponse = requestArray(
                        "GET", memberPath, accessToken
                );

                // Fetch coaches for this club
                String coachPath = "/rest/v1/coaches"
                        + "?club_id=eq." + encodedClubId
                        + "&select=id,coach_name";

                JSONArray coachResponse = requestArray(
                        "GET", coachPath, accessToken
                );

                // Map coach IDs to coach names
                java.util.Map<String, String> coachMap =
                        new java.util.HashMap<>();

                for (int i = 0; i < coachResponse.length(); i++) {

                    JSONObject coach = coachResponse.getJSONObject(i);

                    coachMap.put(
                            coach.optString("id"),
                            coach.optString("coach_name", "")
                    );
                }

                List<JSONObject> result = new ArrayList<>();

                for (int i = 0; i < memberResponse.length(); i++) {

                    JSONObject member = memberResponse.getJSONObject(i);

                    String coachId = member.optString("coach_id", "");

                    String coachName = coachMap.get(coachId);

                    member.put(
                            "coach_name",
                            coachName == null ? "" : coachName
                    );

                    // Generate signed URL for member photo
                    String photoPath = member.optString("photo_path", "");

                    if (!photoPath.isEmpty() && !photoPath.equals("null")) {

                        try {
                            String photoUrl = createMemberPhotoSignedUrl(
                                    photoPath,
                                    accessToken
                            );

                            member.put("photo_url", photoUrl);

                        } catch (Exception photoError) {
                            member.put("photo_url", "");
                        }

                    } else {
                        member.put("photo_url", "");
                    }

                    result.add(member);
                }

                runOnUiThread(() -> {

                    loadingMembers = false;

                    if (isFinishing() || isDestroyed()
                            || !membersScreenOpen) return;

                    allMembers.clear();
                    allMembers.addAll(result);

                    txtMemberCount.setText(
                            String.valueOf(allMembers.size())
                    );

                    filterMembers(
                            edtSearchMember.getText().toString()
                    );
                });

            } catch (Exception e) {

                runOnUiThread(() -> {

                    loadingMembers = false;

                    if (!isFinishing() && !isDestroyed()) {
                        Toast.makeText(
                                DashboardActivity.this,
                                "Unable to load members: " + e.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });
            }
        });
    }

    private String createMemberPhotoSignedUrl(
            String photoPath,
            String token
    ) throws Exception {

        if (photoPath == null || photoPath.trim().isEmpty()) {
            return "";
        }

        String encodedPath = java.net.URLEncoder
                .encode(photoPath, "UTF-8")
                .replace("+", "%20");

        String urlString = SupabaseConfig.SUPABASE_URL
                + "/storage/v1/object/sign/member_photos/"
                + encodedPath;

        HttpURLConnection connection = null;

        try {
            URL url = new URL(urlString);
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

            InputStream stream = status >= 200 && status < 300
                    ? connection.getInputStream()
                    : connection.getErrorStream();

            StringBuilder response = new StringBuilder();

            if (stream != null) {
                try (BufferedReader reader =
                             new BufferedReader(new InputStreamReader(stream))) {

                    String line;

                    while ((line = reader.readLine()) != null) {
                        response.append(line);
                    }
                }
            }

            if (status < 200 || status >= 300) {
                throw new Exception("Signed URL error: " + response);
            }

            JSONObject json = new JSONObject(response.toString());

            String signedURL = json.optString("signedURL", "");

            if (signedURL.isEmpty()) {
                throw new Exception("Signed URL not returned by Supabase.");
            }

            if (signedURL.startsWith("http")) {
                return signedURL;
            }

            return SupabaseConfig.SUPABASE_URL
                    + "/storage/v1" + signedURL;

        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private void filterMembers(String query) {

        if (memberAdapter == null) return;

        displayedMembers.clear();

        String search = query.toLowerCase().trim();

        for (JSONObject member : allMembers) {

            String name = member.optString("member_name", "");
            String phone = member.optString("phone", "");
            String plan = member.optString("membership_plan", "");
            String coach = member.optString("coach_name", "");

            if (name.toLowerCase().contains(search)
                    || phone.toLowerCase().contains(search)
                    || plan.toLowerCase().contains(search)
                    || coach.toLowerCase().contains(search)) {

                displayedMembers.add(member);
            }
        }

        memberAdapter.notifyDataSetChanged();

        if (displayedMembers.isEmpty()) {
            layoutEmptyMembers.setVisibility(View.VISIBLE);
            recyclerMembers.setVisibility(View.GONE);
        } else {
            layoutEmptyMembers.setVisibility(View.GONE);
            recyclerMembers.setVisibility(View.VISIBLE);
        }
    }

    private void loadCoaches() {

        if (loadingCoaches || !coachesScreenOpen) return;

        String accessToken = SessionManager.getAccessToken(this);

        if (accessToken == null || accessToken.isEmpty()) {
            Toast.makeText(this,
                    "Please log in again.",
                    Toast.LENGTH_LONG).show();
            return;
        }

        loadingCoaches = true;

        executor.execute(() -> {

            try {

                String userId = getAuthenticatedUserId(accessToken);

                currentClubId = getOwnerClubId(userId, accessToken);

                String path = "/rest/v1/coaches"
                        + "?club_id=eq."
                        + URLEncoder.encode(currentClubId, "UTF-8")
                        + "&select=id,coach_name,phone,email,specialization,"
                        + "experience_years,joining_date,is_active,created_at"
                        + "&order=created_at.desc";

                JSONArray response = requestArray(
                        "GET", path, accessToken
                );

                List<JSONObject> result = new ArrayList<>();

                for (int i = 0; i < response.length(); i++) {
                    result.add(response.getJSONObject(i));
                }

                runOnUiThread(() -> {

                    loadingCoaches = false;

                    if (isFinishing() || isDestroyed()
                            || !coachesScreenOpen) return;

                    allCoaches.clear();
                    allCoaches.addAll(result);

                    txtTotalCoaches.setText(
                            String.valueOf(allCoaches.size())
                    );

                    filterCoaches(
                            edtSearchCoach.getText().toString()
                    );
                });

            } catch (Exception e) {

                runOnUiThread(() -> {

                    loadingCoaches = false;

                    if (!isFinishing() && !isDestroyed()) {

                        new AlertDialog.Builder(DashboardActivity.this)
                                .setTitle("Supabase Error")
                                .setMessage(e.getMessage())
                                .setPositiveButton("OK", null)
                                .show();
                    }
                });
            }
        });
    }

    private String getAuthenticatedUserId(String token)
            throws Exception {

        JSONObject user = requestObject(
                "GET",
                "/auth/v1/user",
                token
        );

        String userId = user.optString("id", "");

        if (userId.isEmpty()) {
            throw new Exception("Unable to identify logged-in user.");
        }

        return userId;
    }

    private String getOwnerClubId(String userId, String token)
            throws Exception {

        String path = "/rest/v1/club_users"
                + "?user_id=eq."
                + URLEncoder.encode(userId, "UTF-8")
                + "&role=eq.owner"
                + "&select=club_id";

        JSONArray result = requestArray("GET", path, token);

        if (result.length() == 0) {
            throw new Exception("No club found for this owner account.");
        }

        if (result.length() > 1) {
            throw new Exception(
                    "Multiple clubs found. Club selection is required."
            );
        }

        String clubId = result.getJSONObject(0).optString("club_id", "");

        if (clubId.isEmpty() || clubId.equals("null")) {
            throw new Exception("Club ID is missing.");
        }

        return clubId;
    }

    private void filterCoaches(String query) {

        if (coachAdapter == null) return;

        List<JSONObject> filtered = new ArrayList<>();

        String search = query.toLowerCase().trim();

        for (JSONObject coach : allCoaches) {

            String name = coach.optString("coach_name", "");
            String phone = coach.optString("phone", "");
            String specialization =
                    coach.optString("specialization", "");

            if (name.toLowerCase().contains(search)
                    || phone.toLowerCase().contains(search)
                    || specialization.toLowerCase().contains(search)) {

                filtered.add(coach);
            }
        }

        coachAdapter.setCoaches(filtered);

        if (allCoaches.isEmpty()) {
            layoutEmptyCoaches.setVisibility(View.VISIBLE);
            recyclerCoaches.setVisibility(View.GONE);

        } else if (filtered.isEmpty()) {
            layoutEmptyCoaches.setVisibility(View.VISIBLE);
            recyclerCoaches.setVisibility(View.GONE);

        } else {
            layoutEmptyCoaches.setVisibility(View.GONE);
            recyclerCoaches.setVisibility(View.VISIBLE);
        }
    }

    // SUPABASE REQUESTS

    private HttpURLConnection openConnection(
            String method, String path, String token)
            throws Exception {

        URL url = new URL(SupabaseConfig.SUPABASE_URL + path);

        HttpURLConnection connection =
                (HttpURLConnection) url.openConnection();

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
                "Accept", "application/json"
        );


        connection.setRequestProperty(
                "Accept-Profile", "public"
        );

        connection.setRequestProperty(
                "Content-Profile", "public"
        );

        return connection;
    }

    private void deleteMember(JSONObject member) {

        String memberId = member.optString("id", "");
        String memberName = member.optString(
                "member_name", "Member"
        );

        String accessToken = SessionManager.getAccessToken(this);

        if (memberId.isEmpty() || accessToken == null
                || accessToken.isEmpty()) {
            Toast.makeText(this,
                    "Unable to delete member. Please log in again.",
                    Toast.LENGTH_LONG).show();
            return;
        }

        executor.execute(() -> {
            try {
                String userId = getAuthenticatedUserId(accessToken);
                String clubId = getOwnerClubId(userId, accessToken);

                String path = "/rest/v1/members"
                        + "?id=eq." + URLEncoder.encode(memberId, "UTF-8")
                        + "&club_id=eq." + URLEncoder.encode(clubId, "UTF-8");

                HttpURLConnection connection =
                        openConnection("DELETE", path, accessToken);

                connection.setRequestProperty(
                        "Prefer", "return=representation"
                );

                int status = connection.getResponseCode();
                String response = readResponse(connection, status);
                connection.disconnect();

                if (status < 200 || status >= 300) {
                    throw new Exception(response);
                }

                JSONArray deletedRows = new JSONArray(response);

                if (deletedRows.length() == 0) {
                    throw new Exception(
                            "No member was deleted. Check your Supabase DELETE policy."
                    );
                }

                runOnUiThread(() -> {
                    Toast.makeText(
                            DashboardActivity.this,
                            memberName + " deleted successfully.",
                            Toast.LENGTH_SHORT
                    ).show();

                    showMembersScreen();
                });

            } catch (Exception e) {
                runOnUiThread(() ->
                        Toast.makeText(
                                DashboardActivity.this,
                                "Delete failed: " + e.getMessage(),
                                Toast.LENGTH_LONG
                        ).show()
                );
            }
        });
    }

    private JSONObject requestObject(
            String method, String path, String token)
            throws Exception {

        HttpURLConnection connection =
                openConnection(method, path, token);

        int status = connection.getResponseCode();
        String response = readResponse(connection, status);

        connection.disconnect();

        if (status < 200 || status >= 300) {
            throw new Exception(response);
        }

        return new JSONObject(response);
    }

    private JSONArray requestArray(
            String method, String path, String token)
            throws Exception {

        HttpURLConnection connection =
                openConnection(method, path, token);

        int status = connection.getResponseCode();
        String response = readResponse(connection, status);

        connection.disconnect();

        if (status < 200 || status >= 300) {
            throw new Exception(response);
        }

        return new JSONArray(response);
    }

    private String readResponse(
            HttpURLConnection connection, int status)
            throws Exception {

        InputStream input = (status >= 200 && status < 300)
                ? connection.getInputStream()
                : connection.getErrorStream();

        if (input == null) return "";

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

    // THEME

    private void showThemeDialog() {

        String[] themes = {
                "Light Mode",
                "Dark Mode",
                "System Default"
        };

        new AlertDialog.Builder(this)
                .setTitle("Choose App Theme")
                .setItems(themes, (dialog, which) -> {

                    SharedPreferences preferences =
                            getSharedPreferences(
                                    "AppSettings", MODE_PRIVATE
                            );

                    if (which == 0) {
                        preferences.edit().putInt("theme", 1).apply();

                        AppCompatDelegate.setDefaultNightMode(
                                AppCompatDelegate.MODE_NIGHT_NO
                        );

                    } else if (which == 1) {
                        preferences.edit().putInt("theme", 2).apply();

                        AppCompatDelegate.setDefaultNightMode(
                                AppCompatDelegate.MODE_NIGHT_YES
                        );

                    } else {
                        preferences.edit().putInt("theme", 0).apply();

                        AppCompatDelegate.setDefaultNightMode(
                                AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
                        );
                    }
                })
                .show();
    }

    // LOGOUT

    private void logout() {

        new AlertDialog.Builder(this)
                .setTitle("Logout")
                .setMessage("Are you sure you want to logout?")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Logout", (dialog, which) -> {

                    SessionManager.clearSession(this);

                    Intent intent = new Intent(
                            DashboardActivity.this,
                            MainActivity.class
                    );

                    intent.setFlags(
                            Intent.FLAG_ACTIVITY_NEW_TASK |
                                    Intent.FLAG_ACTIVITY_CLEAR_TASK
                    );

                    startActivity(intent);
                    finish();
                })
                .show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();

        if (executor != null) {
            executor.shutdownNow();
        }
    }
}

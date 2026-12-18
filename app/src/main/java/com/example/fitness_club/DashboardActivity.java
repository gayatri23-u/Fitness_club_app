
package com.example.fitness_club;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import android.app.AlertDialog;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.cardview.widget.CardView;
import androidx.drawerlayout.widget.DrawerLayout;

import com.google.android.material.navigation.NavigationView;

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

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dashboard);

        selectedGreen = getColor(R.color.primary_green);
        normalGrey = getColor(R.color.secondary_text);

        // Main content
        contentContainer = findViewById(R.id.contentContainer);
        homeScrollView = findViewById(R.id.homeScrollView);

        // Drawer
        drawerLayout = findViewById(R.id.drawerLayout);
        navigationView = findViewById(R.id.navigationView);
        txtMenu = findViewById(R.id.txtMenu);

        txtMenu.setOnClickListener(v ->
                drawerLayout.openDrawer(navigationView));

        // Bottom navigation
        navHome = findViewById(R.id.navHome);
        navMembers = findViewById(R.id.navMembers);
        navAttendance = findViewById(R.id.navAttendance);
        navReports = findViewById(R.id.navReports);
        navSettings = findViewById(R.id.navSettings);

        navHome.setOnClickListener(v -> showHome());
        navMembers.setOnClickListener(v -> showSection("Members"));
        navAttendance.setOnClickListener(v -> showSection("Attendance"));
        navReports.setOnClickListener(v -> showSection("Reports"));
        navSettings.setOnClickListener(v -> showSection("Settings"));

        showHome();

        // Quick Action Cards
        CardView cardAddMember = findViewById(R.id.cardAddMember);
        CardView cardManageCoaches = findViewById(R.id.cardManageCoaches);
        CardView cardAttendance = findViewById(R.id.cardAttendance);
        CardView cardWorkoutPlans = findViewById(R.id.cardWorkoutPlans);

        cardAddMember.setOnClickListener(v -> {
            Intent intent = new Intent(
                    DashboardActivity.this,
                    AddMemberActivity.class
            );
            startActivity(intent);
        });

        cardManageCoaches.setOnClickListener(v ->
                showSection("Manage Coaches"));

        cardAttendance.setOnClickListener(v ->
                showSection("Attendance"));

        cardWorkoutPlans.setOnClickListener(v ->
                showSection("Workout Plans"));

        // Dashboard links
        TextView txtViewSchedule = findViewById(R.id.txtViewSchedule);
        txtViewSchedule.setOnClickListener(v ->
                showSection("Class Schedule"));

        TextView txtViewAllActivity =
                findViewById(R.id.txtViewAllActivity);

        txtViewAllActivity.setOnClickListener(v ->
                showSection("Recent Activity"));

        // Drawer menu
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

    // Show Home dashboard
    private void showHome() {

        contentContainer.removeViews(
                1, Math.max(0, contentContainer.getChildCount() - 1)
        );

        homeScrollView.setVisibility(View.VISIBLE);
        updateBottomNavigation(navHome);
    }

    // Show other sections inside the same Activity
    private void showSection(String title) {

        homeScrollView.setVisibility(View.GONE);

        // Remove previously displayed section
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
        description.setText(
                title + " screen\n\nYour " + title +
                        " section will be designed here."
        );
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

        // Highlight selected bottom navigation item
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

    // Update bottom navigation selection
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
}


package com.example.fitness_club;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONObject;

public class SessionManager {

    private static final String PREF_NAME = "FitnessClubSession";
    private static final String ACCESS_TOKEN = "access_token";
    private static final String REFRESH_TOKEN = "refresh_token";
    private static final String EXPIRES_AT = "expires_at";

    public static void saveSession(Context context, JSONObject response) {

        String accessToken = response.optString("access_token", "");
        String refreshToken = response.optString("refresh_token", "");
        long expiresIn = response.optLong("expires_in", 3600);

        if (accessToken.isEmpty() || refreshToken.isEmpty()) {
            throw new IllegalArgumentException("Session tokens missing");
        }

        SharedPreferences prefs = context.getSharedPreferences(
                PREF_NAME, Context.MODE_PRIVATE
        );

        prefs.edit()
                .putString(ACCESS_TOKEN, accessToken)
                .putString(REFRESH_TOKEN, refreshToken)
                .putLong(EXPIRES_AT,
                        System.currentTimeMillis() + expiresIn * 1000L)
                .apply();
    }

    public static String getAccessToken(Context context) {
        return context.getSharedPreferences(
                PREF_NAME, Context.MODE_PRIVATE
        ).getString(ACCESS_TOKEN, null);
    }

    public static String getRefreshToken(Context context) {
        return context.getSharedPreferences(
                PREF_NAME, Context.MODE_PRIVATE
        ).getString(REFRESH_TOKEN, null);
    }

    public static boolean isAccessTokenValid(Context context) {

        SharedPreferences prefs = context.getSharedPreferences(
                PREF_NAME, Context.MODE_PRIVATE
        );

        String token = prefs.getString(ACCESS_TOKEN, null);
        long expiresAt = prefs.getLong(EXPIRES_AT, 0);

        return token != null
                && !token.isEmpty()
                && System.currentTimeMillis() < expiresAt - 60000;
    }

    public static void clearSession(Context context) {
        context.getSharedPreferences(
                PREF_NAME, Context.MODE_PRIVATE
        ).edit().clear().apply();
    }
}

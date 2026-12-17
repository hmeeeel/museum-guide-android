package com.example.myapplication.data.supabase;


import android.util.Base64;
import android.util.Log;

import com.example.myapplication.BuildConfig;

import org.json.JSONObject;

import java.util.concurrent.TimeUnit;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;

public class SupabaseClient {

    public static final String SUPABASE_URL = BuildConfig.SUPABASE_URL;
    public static final String SUPABASE_ANON_KEY = BuildConfig.SUPABASE_ANON_KEY;
    public static final MediaType JSON = MediaType.parse("application/json; charset=utf-8");

    private static volatile SupabaseClient instance;
    private final OkHttpClient httpClient;

    private String accessToken;
    private String refreshToken;
    private String userId;

    private SupabaseClient() {
        httpClient = new OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .writeTimeout(30, TimeUnit.SECONDS)
                .build();
    }

    public static SupabaseClient getInstance() {
        if (instance == null) {
            synchronized (SupabaseClient.class) {
                if (instance == null) instance = new SupabaseClient();
            }
        }
        return instance;
    }

    public void setSession(String accessToken, String refreshToken, String userId) {
        this.accessToken  = accessToken;
        this.refreshToken = refreshToken;
        this.userId       = userId;
    }

    public void clearSession() {
        accessToken  = null;
        refreshToken = null;
        userId       = null;
    }
    public String getUserEmail() {
        if (accessToken == null || accessToken.isEmpty()) {
            return null;
        }
        try {
            // JWT - header.payload.signature
            String[] parts = accessToken.split("\\.");
            if (parts.length < 2) return null;

            String base64EncodedBody = parts[1];

            byte[] decodedBytes = Base64.decode(base64EncodedBody, Base64.URL_SAFE | Base64.NO_WRAP | Base64.NO_PADDING);
            String body = new String(decodedBytes, "UTF-8");

            // достаем email
            JSONObject json = new JSONObject(body);
            return json.optString("email", null);

        } catch (Exception e) {
            Log.e("SupabaseClient", "Error decoding JWT for email", e);
            return null;
        }
    }

    private Long numericUserId = null;

    public Long getNumericUserId() {
        return numericUserId;
    }

    public void setNumericUserId(Long id) {
        this.numericUserId = id;
    }

    public String getAccessToken()  { return accessToken; }
    public String getRefreshToken() { return refreshToken; }
    public String getUserId()       { return userId; }
    public boolean isLoggedIn()     { return accessToken != null && userId != null; }
    public OkHttpClient getHttpClient() { return httpClient; }

    public Request.Builder authRequest(String path) {
        return new Request.Builder()
                .url(SUPABASE_URL + "/auth/v1" + path)
                .header("apikey", SUPABASE_ANON_KEY)
                .header("Content-Type", "application/json");
    }

    public Request.Builder dbRequest(String table, String query) {
        String url = SUPABASE_URL + "/rest/v1/" + table;
        if (query != null && !query.isEmpty()) url += "?" + query;

        Request.Builder builder = new Request.Builder()
                .url(url)
                .header("apikey", SUPABASE_ANON_KEY)
                .header("Content-Type", "application/json")
                .header("Prefer", "return=representation");

        if (accessToken != null)
            builder.header("Authorization", "Bearer " + accessToken);

        return builder;
    }
}
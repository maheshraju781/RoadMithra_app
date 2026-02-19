package com.SIMATS.roadapp;

import android.content.Context;
import android.content.SharedPreferences;

public class SessionManager {
    private static final String PREF_NAME = "RoadAppSession";
    private static final String KEY_IS_LOGGED_IN = "isLoggedIn";
    private static final String KEY_USER_TYPE = "userType";
    private static final String KEY_USER_ID = "userId";
    private static final String KEY_USER_NAME = "userName";
    private static final String KEY_USER_PHONE = "userPhone";
    private static final String KEY_USER_EMAIL = "userEmail";
    private static final String KEY_SHOP_ID = "shopId";
    private static final String KEY_SHOP_NAME = "shopName";
    private static final String KEY_SHOP_TYPE = "shopType";
    private static final String KEY_WORKER_ID = "workerIdStr";
    private static final String KEY_IS_OPEN = "isShopOpen";
    private static final String KEY_IS_AVAILABLE = "isWorkerAvailable";

    private SharedPreferences pref;
    private SharedPreferences.Editor editor;
    private Context context;

    public SessionManager(Context context) {
        this.context = context;
        pref = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        editor = pref.edit();
    }

    // Customer login
    public void saveCustomerSession(int id, String name, String phone, String email) {
        editor.putBoolean(KEY_IS_LOGGED_IN, true);
        editor.putString(KEY_USER_TYPE, "customer");
        editor.putInt(KEY_USER_ID, id);
        editor.putString(KEY_USER_NAME, name);
        editor.putString(KEY_USER_PHONE, phone);
        editor.putString(KEY_USER_EMAIL, email != null ? email : "");
        editor.apply();
    }

    // Owner login
    public void saveOwnerSession(int id, String ownerName, String phone, int shopId, String shopName, String shopType, boolean isOpen) {
        editor.putBoolean(KEY_IS_LOGGED_IN, true);
        editor.putString(KEY_USER_TYPE, "owner");
        editor.putInt(KEY_USER_ID, id);
        editor.putString(KEY_USER_NAME, ownerName);
        editor.putString(KEY_USER_PHONE, phone);
        editor.putInt(KEY_SHOP_ID, shopId);
        editor.putString(KEY_SHOP_NAME, shopName);
        editor.putString(KEY_SHOP_TYPE, shopType);
        editor.putBoolean(KEY_IS_OPEN, isOpen);
        editor.apply();
    }

    // Worker login
    public void saveWorkerSession(int id, String name, String phone, String workerIdStr, int shopId, String shopName, String workerType) {
        editor.putBoolean(KEY_IS_LOGGED_IN, true);
        editor.putString(KEY_USER_TYPE, "worker");
        editor.putInt(KEY_USER_ID, id);
        editor.putString(KEY_USER_NAME, name);
        editor.putString(KEY_USER_PHONE, phone);
        editor.putString(KEY_WORKER_ID, workerIdStr);
        editor.putInt(KEY_SHOP_ID, shopId);
        editor.putString(KEY_SHOP_NAME, shopName);
        editor.putString(KEY_SHOP_TYPE, workerType);
        editor.apply();
    }

    // Admin login
    public void saveAdminSession(int id, String username) {
        editor.putBoolean(KEY_IS_LOGGED_IN, true);
        editor.putString(KEY_USER_TYPE, "admin");
        editor.putInt(KEY_USER_ID, id);
        editor.putString(KEY_USER_NAME, username);
        editor.apply();
    }

    public boolean isLoggedIn() { return pref.getBoolean(KEY_IS_LOGGED_IN, false); }
    public String getUserType() { return pref.getString(KEY_USER_TYPE, ""); }
    public int getUserId() { return pref.getInt(KEY_USER_ID, 0); }
    public String getUserName() { return pref.getString(KEY_USER_NAME, ""); }
    public String getUserPhone() { return pref.getString(KEY_USER_PHONE, ""); }
    public String getUserEmail() { return pref.getString(KEY_USER_EMAIL, ""); }
    public int getShopId() { return pref.getInt(KEY_SHOP_ID, 0); }
    public String getShopName() { return pref.getString(KEY_SHOP_NAME, ""); }
    public String getShopType() { return pref.getString(KEY_SHOP_TYPE, ""); }
    public String getWorkerIdStr() { return pref.getString(KEY_WORKER_ID, ""); }

    public void setShopOpen(boolean isOpen) {
        editor.putBoolean(KEY_IS_OPEN, isOpen);
        editor.apply();
    }
    public boolean isShopOpen() { return pref.getBoolean(KEY_IS_OPEN, false); }

    public void setWorkerAvailable(boolean available) {
        editor.putBoolean(KEY_IS_AVAILABLE, available);
        editor.apply();
    }
    public boolean isWorkerAvailable() { return pref.getBoolean(KEY_IS_AVAILABLE, true); }

    public void logout() {
        editor.clear();
        editor.apply();
    }
}

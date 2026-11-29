package com.example.volunteersmatch.common;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * MERGE POINT with team 1.
 * Dev mode: values are stored in SharedPreferences.
 * At merge: getUserId() -> FirebaseAuth.getInstance().getCurrentUser().getUid()
 *           getRole()   -> read users/{uid}/role (cache it here after login)
 * The rest of the app only calls these methods, so nothing else changes.
 */
public class SessionManager {
    private static final String PREFS = "vm_session";
    private static final String KEY_UID = "uid";
    private static final String KEY_ROLE = "role";
    private static final String KEY_NAME = "name";

    private final SharedPreferences prefs;

    public SessionManager(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public void saveDevSession(String uid, String role, String name) {
        prefs.edit().putString(KEY_UID, uid).putString(KEY_ROLE, role).putString(KEY_NAME, name).apply();
    }

    public String getUserId() { return prefs.getString(KEY_UID, null); }
    public String getRole() { return prefs.getString(KEY_ROLE, null); }
    public String getUserName() { return prefs.getString(KEY_NAME, ""); }
    public boolean isLoggedIn() { return getUserId() != null && getRole() != null; }
    public void clear() { prefs.edit().clear().apply(); }
}
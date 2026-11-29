package com.example.volunteermatch.firebase;

import android.util.Log;

import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.example.volunteermatch.R;
import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.FirebaseTooManyRequestsException;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseAuthWeakPasswordException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestoreException;

public class AuthManager {

    private static final String TAG = "AuthManager";

    // Résultat d'une inscription ou d'une connexion : l'uid du compte
    public interface AuthCallback {
        void onSuccess(String uid);

        void onError(@StringRes int messageResId);
    }

    // Résultat d'une opération sans valeur de retour
    public interface SimpleCallback {
        void onSuccess();

        void onError(@StringRes int messageResId);
    }

    private final FirebaseAuth auth = FirebaseAuth.getInstance();

    // ------------------------------------------------------------
    // Session
    // ------------------------------------------------------------

    // Identifiant de l'utilisateur connecté, ou null si personne n'est connecté
    @Nullable
    public String getCurrentUid() {
        FirebaseUser user = auth.getCurrentUser();
        return user == null ? null : user.getUid();
    }

    // E-mail de l'utilisateur connecté, ou null
    @Nullable
    public String getCurrentEmail() {
        FirebaseUser user = auth.getCurrentUser();
        return user == null ? null : user.getEmail();
    }

    public boolean isLoggedIn() {
        return auth.getCurrentUser() != null;
    }

    // ------------------------------------------------------------
    // Inscription, connexion, déconnexion, mot de passe
    // ------------------------------------------------------------

    // Crée le compte dans Firebase Authentication
    public void register(String email, String password, AuthCallback callback) {
        Log.d(TAG, "Creating Auth user for: " + email);
        auth.createUserWithEmailAndPassword(email, password)
                .addOnSuccessListener(result -> {
                    FirebaseUser user = result.getUser();
                    if (user != null) {
                        Log.d(TAG, "Auth user created successfully: " + user.getUid());
                        callback.onSuccess(user.getUid());
                    } else {
                        Log.e(TAG, "Auth creation succeeded but user is null");
                        callback.onError(R.string.error_auth_generic);
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Auth creation failed for " + email, e);
                    callback.onError(errorMessage(e));
                });
    }

    // Connecte l'utilisateur
    public void login(String email, String password, AuthCallback callback) {
        Log.d(TAG, "Logging in user: " + email);
        auth.signInWithEmailAndPassword(email, password)
                .addOnSuccessListener(result -> {
                    FirebaseUser user = result.getUser();
                    if (user != null) {
                        Log.d(TAG, "Login success for uid: " + user.getUid());
                        callback.onSuccess(user.getUid());
                    } else {
                        Log.e(TAG, "Login succeeded but user is null");
                        callback.onError(R.string.error_auth_generic);
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Login failed for " + email, e);
                    callback.onError(errorMessage(e));
                });
    }

    // Envoie l'e-mail de réinitialisation du mot de passe
    public void sendPasswordReset(String email, SimpleCallback callback) {
        Log.d(TAG, "Sending password reset to: " + email);
        auth.sendPasswordResetEmail(email)
                .addOnSuccessListener(unused -> {
                    Log.d(TAG, "Password reset email sent to: " + email);
                    callback.onSuccess();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Password reset failed for: " + email, e);
                    callback.onError(errorMessage(e));
                });
    }

    public void logout() {
        Log.d(TAG, "Logging out user");
        auth.signOut();
    }

    // Supprime le compte qui vient d'être créé (retour en arrière si l'inscription échoue)
    public void deleteCurrentAccount() {
        FirebaseUser user = auth.getCurrentUser();
        if (user != null) {
            Log.d(TAG, "Deleting current Auth user: " + user.getUid());
            user.delete().addOnFailureListener(e -> {
                Log.e(TAG, "Failed to delete account, signing out instead", e);
                auth.signOut();
            });
        }
    }

    // ------------------------------------------------------------
    // Conversion d'une erreur en texte (utilisée aussi par les autres repositories)
    // ------------------------------------------------------------
    @StringRes
    public static int errorMessage(Exception e) {
        // L'ordre compte : WeakPassword hérite de InvalidCredentials
        if (e instanceof FirebaseAuthWeakPasswordException) {
            return R.string.error_password_short;
        }
        if (e instanceof FirebaseAuthUserCollisionException) {
            return R.string.error_email_in_use;
        }
        if (e instanceof FirebaseAuthInvalidUserException) {
            return R.string.error_user_not_found;
        }
        if (e instanceof FirebaseAuthInvalidCredentialsException) {
            String code = ((FirebaseAuthInvalidCredentialsException) e).getErrorCode();
            if ("ERROR_INVALID_EMAIL".equals(code)) {
                return R.string.error_email_invalid;
            }
            return R.string.error_wrong_credentials;
        }
        if (e instanceof FirebaseTooManyRequestsException) {
            return R.string.error_too_many_requests;
        }
        if (e instanceof FirebaseNetworkException) {
            return R.string.error_network;
        }
        if (e instanceof FirebaseFirestoreException) {
            FirebaseFirestoreException.Code code = ((FirebaseFirestoreException) e).getCode();
            if (code == FirebaseFirestoreException.Code.UNAVAILABLE) {
                return R.string.error_network;
            }
            if (code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                return R.string.error_permission;
            }
        }
        return R.string.error_auth_generic;
    }
}

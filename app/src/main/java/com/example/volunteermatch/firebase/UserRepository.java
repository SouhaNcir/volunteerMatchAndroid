package com.example.volunteermatch.firebase;

import android.util.Log;

import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.example.volunteermatch.models.User;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.WriteBatch;

import java.util.HashMap;
import java.util.Map;

public class UserRepository {

    private static final String TAG = "UserRepository";

    // Noms des collections Firestore (partagés avec les autres repositories)
    public static final String COLLECTION_USERS = "users";
    public static final String COLLECTION_PARTICIPANTS = "participants";
    public static final String COLLECTION_ASSOCIATIONS = "associations";

    // Informations privées d'un profil : <collection>/<uid>/private/info
    public static final String SUBCOLLECTION_PRIVATE = "private";
    public static final String DOCUMENT_PRIVATE_INFO = "info";

    // Résultat d'une écriture
    public interface Callback {
        void onSuccess();

        void onError(@StringRes int messageResId);
    }

    // Résultat de la lecture du rôle (role = null si le document n'existe pas)
    public interface RoleCallback {
        void onRole(@Nullable String role);

        void onError(@StringRes int messageResId);
    }

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();

    // ------------------------------------------------------------
    // Création d'un participant : users + participants + private/info
    // ------------------------------------------------------------
    public void createParticipant(String uid, String email, String fullName,
                                  String city, Callback callback) {
        Log.d(TAG, "createParticipant batch starting for uid=" + uid);
        WriteBatch batch = db.batch();

        batch.set(userRef(uid), userData(uid, email, User.ROLE_PARTICIPANT));

        // Document public
        Map<String, Object> profile = new HashMap<>();
        profile.put("uid", uid);
        profile.put("nomComplet", fullName);
        profile.put("ville", city);
        batch.set(db.collection(COLLECTION_PARTICIPANTS).document(uid), profile);

        // Document privé (téléphone)
        Map<String, Object> privateInfo = new HashMap<>();
        privateInfo.put("telephone", "");
        batch.set(privateRef(COLLECTION_PARTICIPANTS, uid), privateInfo);

        commit(batch, callback);
    }

    // ------------------------------------------------------------
    // Création d'une association : users + associations + private/info
    // ------------------------------------------------------------
    public void createAssociation(String uid, String email, String name,
                                  String city, Callback callback) {
        Log.d(TAG, "createAssociation batch starting for uid=" + uid);
        WriteBatch batch = db.batch();

        batch.set(userRef(uid), userData(uid, email, User.ROLE_ASSOCIATION));

        // Document public
        Map<String, Object> profile = new HashMap<>();
        profile.put("uid", uid);
        profile.put("nom", name);
        profile.put("ville", city);
        profile.put("createdAt", FieldValue.serverTimestamp());
        batch.set(db.collection(COLLECTION_ASSOCIATIONS).document(uid), profile);

        // Document privé (e-mail de contact et téléphone)
        Map<String, Object> privateInfo = new HashMap<>();
        privateInfo.put("emailContact", email);
        privateInfo.put("telephone", "");
        batch.set(privateRef(COLLECTION_ASSOCIATIONS, uid), privateInfo);

        commit(batch, callback);
    }

    // ------------------------------------------------------------
    // Lecture du rôle d'un utilisateur
    // ------------------------------------------------------------
    public void getRole(String uid, RoleCallback callback) {
        Log.d(TAG, "Fetching role for uid=" + uid);
        userRef(uid).get()
                .addOnSuccessListener(snapshot -> {
                    if (snapshot.exists()) {
                        String role = snapshot.getString("role");
                        Log.d(TAG, "Role fetched for uid=" + uid + ": " + role);
                        callback.onRole(role);
                    } else {
                        Log.w(TAG, "No user document found for uid=" + uid);
                        callback.onRole(null);
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error fetching role for uid=" + uid, e);
                    callback.onError(AuthManager.errorMessage(e));
                });
    }

    // ------------------------------------------------------------
    // Outils internes
    // ------------------------------------------------------------
    private DocumentReference userRef(String uid) {
        return db.collection(COLLECTION_USERS).document(uid);
    }

    private DocumentReference privateRef(String collection, String uid) {
        return db.collection(collection).document(uid)
                .collection(SUBCOLLECTION_PRIVATE).document(DOCUMENT_PRIVATE_INFO);
    }

    private Map<String, Object> userData(String uid, String email, String role) {
        Map<String, Object> data = new HashMap<>();
        data.put("uid", uid);
        data.put("email", email);
        data.put("role", role);
        data.put("createdAt", FieldValue.serverTimestamp());
        return data;
    }

    private void commit(WriteBatch batch, Callback callback) {
        batch.commit()
                .addOnSuccessListener(unused -> {
                    Log.d(TAG, "Firestore batch commit successful");
                    callback.onSuccess();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Firestore batch commit failed", e);
                    callback.onError(AuthManager.errorMessage(e));
                });
    }
}

package com.example.volunteermatch.firebase;

import androidx.annotation.StringRes;

import com.example.volunteermatch.R;
import com.example.volunteermatch.models.Association;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;
import com.google.firebase.firestore.WriteBatch;

import java.util.HashMap;
import java.util.Map;

public class AssociationRepository {

    // Résultat d'une lecture
    public interface LoadCallback {
        void onLoaded(Association association);

        void onError(@StringRes int messageResId);
    }

    // Résultat d'une écriture
    public interface SaveCallback {
        void onSuccess();

        void onError(@StringRes int messageResId);
    }

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();

    private DocumentReference publicRef(String uid) {
        return db.collection(UserRepository.COLLECTION_ASSOCIATIONS).document(uid);
    }

    private DocumentReference privateRef(String uid) {
        return publicRef(uid)
                .collection(UserRepository.SUBCOLLECTION_PRIVATE)
                .document(UserRepository.DOCUMENT_PRIVATE_INFO);
    }

    // ------------------------------------------------------------
    // Lecture : document public, puis (si demandé) e-mail de contact et téléphone
    // ------------------------------------------------------------
    public void getProfile(String uid, boolean includePrivate, LoadCallback callback) {
        publicRef(uid).get()
                .addOnSuccessListener(snapshot -> {
                    Association association = snapshot.exists()
                            ? snapshot.toObject(Association.class) : null;
                    if (association == null) {
                        callback.onError(R.string.error_profile_not_found);
                        return;
                    }
                    association.setUid(snapshot.getId());

                    if (!includePrivate) {
                        callback.onLoaded(association);
                        return;
                    }

                    // E-mail de contact et téléphone : lisibles uniquement par le propriétaire
                    privateRef(uid).get()
                            .addOnSuccessListener(privateSnapshot -> {
                                String email = privateSnapshot.getString("emailContact");
                                String phone = privateSnapshot.getString("telephone");
                                association.setEmailContact(email == null ? "" : email);
                                association.setTelephone(phone == null ? "" : phone);
                                callback.onLoaded(association);
                            })
                            .addOnFailureListener(e ->
                                    callback.onError(AuthManager.errorMessage(e)));
                })
                .addOnFailureListener(e -> callback.onError(AuthManager.errorMessage(e)));
    }

    // ------------------------------------------------------------
    // Modification : public + privé en un seul lot
    // ------------------------------------------------------------
    public void updateProfile(String uid, String name, String slogan, String description,
                              String domains, String city, String website,
                              String contactEmail, String phone, SaveCallback callback) {
        WriteBatch batch = db.batch();

        // Champs publics (seulement ceux autorisés par les règles)
        Map<String, Object> publicData = new HashMap<>();
        publicData.put("nom", name);
        publicData.put("slogan", slogan);
        publicData.put("description", description);
        publicData.put("domainesAction", domains);
        publicData.put("ville", city);
        publicData.put("siteWeb", website);
        batch.update(publicRef(uid), publicData);

        // Champs privés
        Map<String, Object> privateData = new HashMap<>();
        privateData.put("emailContact", contactEmail);
        privateData.put("telephone", phone);
        batch.set(privateRef(uid), privateData, SetOptions.merge());

        batch.commit()
                .addOnSuccessListener(unused -> callback.onSuccess())
                .addOnFailureListener(e -> callback.onError(AuthManager.errorMessage(e)));
    }
}
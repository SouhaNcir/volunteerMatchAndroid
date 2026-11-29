package com.example.volunteermatch.firebase;

import androidx.annotation.StringRes;

import com.example.volunteermatch.R;
import com.example.volunteermatch.models.Participant;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;
import com.google.firebase.firestore.WriteBatch;

import java.util.HashMap;
import java.util.Map;

public class ParticipantRepository {

    // Résultat d'une lecture
    public interface LoadCallback {
        void onLoaded(Participant participant);

        void onError(@StringRes int messageResId);
    }

    // Résultat d'une écriture
    public interface SaveCallback {
        void onSuccess();

        void onError(@StringRes int messageResId);
    }

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();

    private DocumentReference publicRef(String uid) {
        return db.collection(UserRepository.COLLECTION_PARTICIPANTS).document(uid);
    }

    private DocumentReference privateRef(String uid) {
        return publicRef(uid)
                .collection(UserRepository.SUBCOLLECTION_PRIVATE)
                .document(UserRepository.DOCUMENT_PRIVATE_INFO);
    }

    // ------------------------------------------------------------
    // Lecture : document public, puis (si demandé) le téléphone privé
    // ------------------------------------------------------------
    public void getProfile(String uid, boolean includePrivate, LoadCallback callback) {
        publicRef(uid).get()
                .addOnSuccessListener(snapshot -> {
                    Participant participant = snapshot.exists()
                            ? snapshot.toObject(Participant.class) : null;
                    if (participant == null) {
                        callback.onError(R.string.error_profile_not_found);
                        return;
                    }
                    participant.setUid(snapshot.getId());

                    if (!includePrivate) {
                        callback.onLoaded(participant);
                        return;
                    }

                    // Téléphone : lisible uniquement par le propriétaire
                    privateRef(uid).get()
                            .addOnSuccessListener(privateSnapshot -> {
                                String phone = privateSnapshot.getString("telephone");
                                participant.setTelephone(phone == null ? "" : phone);
                                callback.onLoaded(participant);
                            })
                            .addOnFailureListener(e ->
                                    callback.onError(AuthManager.errorMessage(e)));
                })
                .addOnFailureListener(e -> callback.onError(AuthManager.errorMessage(e)));
    }

    // ------------------------------------------------------------
    // Modification : public + privé en un seul lot
    // ------------------------------------------------------------
    public void updateProfile(String uid, String fullName, String city,
                              String interests, String phone, SaveCallback callback) {
        WriteBatch batch = db.batch();

        // Champs publics (seulement ceux autorisés par les règles)
        Map<String, Object> publicData = new HashMap<>();
        publicData.put("nomComplet", fullName);
        publicData.put("ville", city);
        publicData.put("interets", interests);
        batch.update(publicRef(uid), publicData);

        // Champ privé
        Map<String, Object> privateData = new HashMap<>();
        privateData.put("telephone", phone);
        batch.set(privateRef(uid), privateData, SetOptions.merge());

        batch.commit()
                .addOnSuccessListener(unused -> callback.onSuccess())
                .addOnFailureListener(e -> callback.onError(AuthManager.errorMessage(e)));
    }
}
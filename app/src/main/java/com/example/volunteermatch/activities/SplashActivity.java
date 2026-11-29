package com.example.volunteermatch.activities;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.example.volunteermatch.R;
import com.example.volunteermatch.firebase.AuthManager;
import com.example.volunteermatch.firebase.UserRepository;
import com.example.volunteermatch.models.User;

public class SplashActivity extends AppCompatActivity {

    private static final long SPLASH_DELAY_MS =10000;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final AuthManager authManager = new AuthManager();
    private final UserRepository userRepository = new UserRepository();

    // Code exécuté après le délai : vérifier la session
    private final Runnable checkSessionTask = this::checkSession;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        handler.postDelayed(checkSessionTask, SPLASH_DELAY_MS);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacks(checkSessionTask);
    }

    // Personne de connecté : Welcome. Sinon : accueil selon le rôle.
    private void checkSession() {
        String uid = authManager.getCurrentUid();
        if (uid == null) {
            goTo(WelcomeActivity.class);
            return;
        }

        userRepository.getRole(uid, new UserRepository.RoleCallback() {
            @Override
            public void onRole(@Nullable String role) {
                if (isFinishing() || isDestroyed()) return;

                if (User.ROLE_PARTICIPANT.equals(role)) {
                    goTo(ParticipantHomeActivity.class);
                } else if (User.ROLE_ASSOCIATION.equals(role)) {
                    goTo(AssociationHomeActivity.class);
                } else {
                    // Compte sans profil valide : on le déconnecte
                    authManager.logout();
                    goTo(WelcomeActivity.class);
                }
            }

            @Override
            public void onError(int messageResId) {
                if (isFinishing() || isDestroyed()) return;
                Toast.makeText(SplashActivity.this, messageResId, Toast.LENGTH_LONG).show();
                goTo(WelcomeActivity.class);
            }
        });
    }

    private void goTo(Class<?> destination) {
        startActivity(new Intent(this, destination));
        finish();
    }
}
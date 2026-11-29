package com.example.volunteersmatch;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.example.volunteersmatch.association.MainAssociationActivity;
import com.example.volunteersmatch.common.Constants;
import com.example.volunteersmatch.common.SessionManager;
import com.example.volunteersmatch.dev.DevLoginActivity;
import com.example.volunteersmatch.participant.MainParticipantActivity;

/** Router: no UI. Reads the session and opens the right space. */
public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        SessionManager session = new SessionManager(this);
        Intent intent;
        if (!session.isLoggedIn()) {
            intent = new Intent(this, DevLoginActivity.class);   // at merge: team 1's login screen
        } else if (Constants.ROLE_ASSOCIATION.equals(session.getRole())) {
            intent = new Intent(this, MainAssociationActivity.class);
        } else {
            intent = new Intent(this, MainParticipantActivity.class);
        }
        startActivity(intent);
        finish();
    }
}
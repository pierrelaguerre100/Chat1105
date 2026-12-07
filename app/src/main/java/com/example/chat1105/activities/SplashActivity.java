package com.example.chat1105.activities;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import androidx.appcompat.app.AppCompatActivity;

import com.example.chat1105.R;
import com.example.chat1105.utilites.Constants;
import com.example.chat1105.utilites.PreferenceManager;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.Locale;

public class SplashActivity extends AppCompatActivity {
    /**
     * Displays the splash screen briefly and routes the user based on authentication state.
     *
     * @param savedInstanceState previously saved activity state, if any
     */
    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        FirebaseAuth auth = FirebaseAuth.getInstance();

        if (auth != null) {
            Log.d("Firebase", "Connected");
        }

        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            com.google.firebase.auth.FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
            if (user == null) {
                startActivity(new Intent(this, SignInActivity.class));
                finish();
                return;
            }

            PreferenceManager preferenceManager = new PreferenceManager(getApplicationContext());
            FirebaseFirestore.getInstance().collection(Constants.KEY_COLLECTION_USERS).document(user.getUid()).get()
                    .addOnCompleteListener(task -> {
                        String name = user.getDisplayName();
                        String image = "";
                        if (task.isSuccessful() && task.getResult() != null && task.getResult().exists()) {
                            String profileName = task.getResult().getString(Constants.KEY_NAME);
                            String profileImage = task.getResult().getString(Constants.KEY_IMAGE);
                            if (profileName != null) name = profileName;
                            if (profileImage != null) image = profileImage;
                        }
                        if (name == null || name.trim().isEmpty()) {
                            name = user.getEmail() == null ? "" : user.getEmail();
                        }

                        String email = user.getEmail() == null ? "" : user.getEmail();
                        preferenceManager.putBoolean(Constants.KEY_IS_SIGNED_IN, true);
                        preferenceManager.putString(Constants.KEY_USER_ID, user.getUid());
                        preferenceManager.putString(Constants.KEY_EMAIL, email);
                        preferenceManager.putString(Constants.KEY_EMAIL_LOWERCASE, email.toLowerCase(Locale.ROOT));
                        preferenceManager.putString(Constants.KEY_NAME, name);
                        preferenceManager.putString(Constants.KEY_IMAGE, image);

                        Intent intent = new Intent(this, MainActivity.class);
                        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        startActivity(intent);
                        finish();
                    });
        }, 2000);
    }
}
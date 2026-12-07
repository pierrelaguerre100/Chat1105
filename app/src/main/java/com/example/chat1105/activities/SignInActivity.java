package com.example.chat1105.activities;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.chat1105.R;
import com.example.chat1105.utilites.Constants;
import com.example.chat1105.utilites.PreferenceManager;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Locale;

public class SignInActivity extends AppCompatActivity {
    private FirebaseAuth firebaseAuth;
    private PreferenceManager preferenceManager;
    private EditText inputEmail;
    private EditText inputPassword;
    private MaterialButton buttonSignIn;
    private ProgressBar progressBar;

    /**
     * Initializes sign-in controls and redirects an already authenticated user.
     *
     * @param savedInstanceState previously saved activity state, if any
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sign_in);
        firebaseAuth = FirebaseAuth.getInstance();
        preferenceManager = new PreferenceManager(getApplicationContext());

        inputEmail = findViewById(R.id.inputEmail);
        inputPassword = findViewById(R.id.inputPassword);
        buttonSignIn = findViewById(R.id.buttonSignIn);
        progressBar = findViewById(R.id.progressBar);

        if (firebaseAuth.getCurrentUser() != null) {
            openMainActivity();
            return;
        }

        findViewById(R.id.textCreateNewAccount).setOnClickListener(v ->
                startActivity(new Intent(this, SignUpActivity.class)));
        buttonSignIn.setOnClickListener(v -> {
            if (isValidSignInDetails()) signIn();
        });
    }

    /**
     * Checks whether the entered email and password are valid.
     *
     * @return true if the sign-in details are complete and valid
     */
    private boolean isValidSignInDetails() {
        String email = inputEmail.getText().toString().trim();
        String password = inputPassword.getText().toString();
        if (email.isEmpty()) { showToast("Please enter your email"); return false; }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) { showToast("Please enter a valid email"); return false; }
        if (password.isEmpty()) { showToast("Please enter your password"); return false; }
        return true;
    }

    /** Authenticates the entered credentials with Firebase. */
    private void signIn() {
        loading(true);
        String email = inputEmail.getText().toString().trim().toLowerCase(Locale.ROOT);
        String password = inputPassword.getText().toString();
        firebaseAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    if (!task.isSuccessful()) {
                        loading(false);
                        showToast(task.getException() == null ? "Sign-in failed" : task.getException().getMessage());
                        return;
                    }
                    FirebaseUser user = firebaseAuth.getCurrentUser();
                    if (user == null) {
                        loading(false);
                        showToast("Signed in, but the account could not be loaded.");
                        return;
                    }
                    loadProfile(user);
                });
    }

    /**
     * Loads and stores the signed-in user's profile information.
     *
     * @param user the authenticated Firebase user
     */
    private void loadProfile(FirebaseUser user) {
        FirebaseFirestore.getInstance().collection(Constants.KEY_COLLECTION_USERS).document(user.getUid()).get()
                .addOnCompleteListener(this, task -> {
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

                    String emailLowercase = user.getEmail() == null ? "" : user.getEmail().toLowerCase(Locale.ROOT);
                    preferenceManager.putBoolean(Constants.KEY_IS_SIGNED_IN, true);
                    preferenceManager.putString(Constants.KEY_USER_ID, user.getUid());
                    preferenceManager.putString(Constants.KEY_EMAIL, user.getEmail());
                    preferenceManager.putString(Constants.KEY_NAME, name);
                    preferenceManager.putString(Constants.KEY_IMAGE, image);
                    preferenceManager.putString(Constants.KEY_EMAIL_LOWERCASE, emailLowercase);

                    HashMap<String, Object> profileUpdates = new HashMap<>();
                    profileUpdates.put(Constants.KEY_EMAIL_LOWERCASE, emailLowercase);
                    FirebaseFirestore.getInstance().collection(Constants.KEY_COLLECTION_USERS)
                            .document(user.getUid()).update(profileUpdates);

                    loading(false);
                    openMainActivity();
                });
    }

    /**
     * Displays a short application toast.
     *
     * @param message text to display
     */
    private void showToast(String message) {
        Toast.makeText(getApplicationContext(), message, Toast.LENGTH_SHORT).show();
    }

    /**
     * Toggles the loading state of the sign-in controls.
     *
     * @param isLoading true to show loading UI, false to show sign-in controls
     */
    private void loading(boolean isLoading) {
        buttonSignIn.setVisibility(isLoading ? View.INVISIBLE : View.VISIBLE);
        progressBar.setVisibility(isLoading ? View.VISIBLE : View.INVISIBLE);
    }

    /** Opens the main activity and clears the sign-in activity from the back stack. */
    private void openMainActivity() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
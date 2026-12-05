package com.example.chat1105.activities;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.chat1105.databinding.ActivitySignInBinding;
import com.example.chat1105.utilites.Constants;
import com.example.chat1105.utilites.PreferenceManager;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

public class SignInActivity extends AppCompatActivity {

    private ActivitySignInBinding binding;
    private FirebaseAuth firebaseAuth;
    private PreferenceManager preferenceManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        binding = ActivitySignInBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        firebaseAuth = FirebaseAuth.getInstance();
        preferenceManager = new PreferenceManager(getApplicationContext());

        if (firebaseAuth.getCurrentUser() != null) {
            openMainActivity();
            return;
        }
        setListeners();
    }

    private void setListeners() {
        binding.textCreateNewAccount.setOnClickListener(v ->
                startActivity(new Intent(getApplicationContext(), SignUpActivity.class)));

        binding.buttonSignIn.setOnClickListener(v -> {
            if (isValidSignInDetails()) {
                signIn();
            }
        });
    }

    private boolean isValidSignInDetails() {
        String email = binding.inputEmail.getText().toString().trim();
        String password = binding.inputPassword.getText().toString();
        if (email.isEmpty()) {
            showToast("Please enter your email");
            return false;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            showToast("Please enter a valid email");
            return false;
        }
        if (password.isEmpty()) {
            showToast("Please enter your password");
            return false;
        }
        return true;
    }

    private void signIn() {
        loading(true);
        String email = binding.inputEmail.getText().toString().trim();
        String password = binding.inputPassword.getText().toString();
        firebaseAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    if (!task.isSuccessful()) {
                        loading(false);
                        showToast(getErrorMessage(task.getException()));
                        return;
                    }
                    FirebaseUser user = firebaseAuth.getCurrentUser();
                    if (user == null) {
                        loading(false);
                        showToast("Signed in, but the user account could not be loaded.");
                        return;
                    }
                    loadProfile(user);
                });
    }

    private void loadProfile(FirebaseUser user) {
        FirebaseFirestore.getInstance()
                .collection(Constants.KEY_COLLECTION_USERS)
                .document(user.getUid())
                .get()
                .addOnCompleteListener(this, task -> {
                    String name = user.getDisplayName();
                    String image = "";
                    if (task.isSuccessful() && task.getResult() != null
                            && task.getResult().exists()) {
                        String profileName = task.getResult().getString(Constants.KEY_NAME);
                        String profileImage = task.getResult().getString(Constants.KEY_IMAGE);
                        if (profileName != null) {
                            name = profileName;
                        }
                        if (profileImage != null) {
                            image = profileImage;
                        }
                    } else if (!task.isSuccessful()) {
                        showToast("Signed in, but your profile could not be loaded: "
                                + getErrorMessage(task.getException()));
                    }

                    if (name == null || name.trim().isEmpty()) {
                        name = user.getEmail() == null ? "" : user.getEmail();
                    }
                    preferenceManager.putBoolean(Constants.KEY_IS_SIGNED_IN, true);
                    preferenceManager.putString(Constants.KEY_USER_ID, user.getUid());
                    preferenceManager.putString(Constants.KEY_EMAIL, user.getEmail());
                    preferenceManager.putString(Constants.KEY_NAME, name);
                    preferenceManager.putString(Constants.KEY_IMAGE, image);
                    loading(false);
                    openMainActivity();
                });
    }

    private String getErrorMessage(Exception exception) {
        return exception == null || exception.getMessage() == null
                ? "Please try again."
                : exception.getMessage();
    }

    private void showToast(String message) {
        Toast.makeText(getApplicationContext(), message, Toast.LENGTH_SHORT).show();
    }

    private void loading(boolean isLoading) {
        binding.buttonSignIn.setVisibility(isLoading ? View.INVISIBLE : View.VISIBLE);
        binding.progressBar.setVisibility(isLoading ? View.VISIBLE : View.INVISIBLE);
    }

    private void openMainActivity() {
        Intent intent = new Intent(getApplicationContext(), MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
    }
}
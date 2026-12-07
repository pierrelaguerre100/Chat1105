package com.example.chat1105.activities;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.util.Base64;
import android.util.Patterns;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.example.chat1105.R;
import com.example.chat1105.utilites.Constants;
import com.example.chat1105.utilites.PreferenceManager;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.makeramen.roundedimageview.RoundedImageView;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Locale;

public class SignUpActivity extends AppCompatActivity {
    private PreferenceManager preferenceManager;
    private FirebaseAuth firebaseAuth;
    private ActivityResultLauncher<String> imagePicker;
    private String encodeImage;

    private EditText inputName;
    private EditText inputEmail;
    private EditText inputPassword;
    private EditText inputConfirmPassword;
    private RoundedImageView imageProfile;
    private TextView textAddImage;
    private MaterialButton buttonSignUp;
    private ProgressBar progressBar;

    /**
     * Initializes the sign-up controls and image picker.
     *
     * @param savedInstanceState previously saved activity state, if any
     */
    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sign_up);
        preferenceManager = new PreferenceManager(getApplicationContext());
        firebaseAuth = FirebaseAuth.getInstance();

        inputName = findViewById(R.id.inputName);
        inputEmail = findViewById(R.id.inputEmail);
        inputPassword = findViewById(R.id.inputPassword);
        inputConfirmPassword = findViewById(R.id.inputConfirmPassword);
        imageProfile = findViewById(R.id.imageProfile);
        textAddImage = findViewById(R.id.textAddImage);
        buttonSignUp = findViewById(R.id.buttonSignUp);
        progressBar = findViewById(R.id.progressBar);

        imagePicker = registerForActivityResult(new ActivityResultContracts.GetContent(), this::setProfileImage);
        FrameLayout layoutImage = findViewById(R.id.layoutImage);
        layoutImage.setOnClickListener(v -> imagePicker.launch("image/*"));
        textAddImage.setOnClickListener(v -> imagePicker.launch("image/*"));
        findViewById(R.id.textSignIn).setOnClickListener(v -> finish());
        buttonSignUp.setOnClickListener(v -> {
            if (isValidSignUpDetails()) signUp();
        });
    }

    /**
     * Loads and encodes a selected profile image.
     *
     * @param imageUri URI of the selected image
     */
    private void setProfileImage(Uri imageUri) {
        if (imageUri == null) return;
        try (InputStream inputStream = getContentResolver().openInputStream(imageUri)) {
            Bitmap bitmap = BitmapFactory.decodeStream(inputStream);
            if (bitmap == null) { showToast("Could not load that image."); return; }
            imageProfile.setImageBitmap(bitmap);
            textAddImage.setVisibility(View.GONE);
            encodeImage = encodeImage(bitmap);
        } catch (Exception exception) {
            showToast("Could not load that image.");
        }
    }

    /**
     * Checks whether all registration fields contain valid values.
     *
     * @return true if the registration details are valid
     */
    private boolean isValidSignUpDetails() {
        if (inputName.getText().toString().trim().isEmpty()) { showToast("Please Enter your Name"); return false; }
        if (inputEmail.getText().toString().trim().isEmpty()) { showToast("Please Enter your Email"); return false; }
        if (!Patterns.EMAIL_ADDRESS.matcher(inputEmail.getText().toString().trim()).matches()) { showToast("Please Enter your valid Email"); return false; }
        if (inputPassword.getText().toString().isEmpty()) { showToast("Please enter a password"); return false; }
        if (inputPassword.getText().length() < 6) { showToast("Password must be at least 6 characters"); return false; }
        if (inputConfirmPassword.getText().toString().isEmpty()) { showToast("Please confirm your password"); return false; }
        if (!inputPassword.getText().toString().equals(inputConfirmPassword.getText().toString())) { showToast("Password and Confirm password must be the same"); return false; }
        return true;
    }

    /** Creates the Firebase account and saves the user's profile document. */
    private void signUp() {
        loading(true);
        String name = inputName.getText().toString().trim();
        String email = inputEmail.getText().toString().trim().toLowerCase(Locale.ROOT);
        String password = inputPassword.getText().toString();

        firebaseAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    if (!task.isSuccessful()) {
                        loading(false);
                        showToast(task.getException() == null ? "Registration failed" : task.getException().getMessage());
                        return;
                    }
                    FirebaseUser firebaseUser = firebaseAuth.getCurrentUser();
                    if (firebaseUser == null) {
                        loading(false);
                        showToast("Account was created, but the account could not be loaded.");
                        return;
                    }

                    HashMap<String, Object> user = new HashMap<>();
                    user.put(Constants.KEY_USER_ID, firebaseUser.getUid());
                    user.put(Constants.KEY_NAME, name);
                    user.put(Constants.KEY_EMAIL, email);
                    user.put(Constants.KEY_EMAIL_LOWERCASE, email);
                    user.put(Constants.KEY_IMAGE, encodeImage == null ? "" : encodeImage);
                    user.put(Constants.KEY_USERNAME, name.toLowerCase(Locale.ROOT).replace(" ", ""));

                    FirebaseFirestore.getInstance().collection(Constants.KEY_COLLECTION_USERS)
                            .document(firebaseUser.getUid()).set(user)
                            .addOnCompleteListener(this, profileTask -> {
                                loading(false);
                                if (!profileTask.isSuccessful()) {
                                    showToast("Your account was created, but profile saving failed.");
                                    return;
                                }
                                preferenceManager.putBoolean(Constants.KEY_IS_SIGNED_IN, true);
                                preferenceManager.putString(Constants.KEY_USER_ID, firebaseUser.getUid());
                                preferenceManager.putString(Constants.KEY_EMAIL, email);
                                preferenceManager.putString(Constants.KEY_EMAIL_LOWERCASE, email);
                                preferenceManager.putString(Constants.KEY_NAME, name);
                                preferenceManager.putString(Constants.KEY_IMAGE, encodeImage == null ? "" : encodeImage);
                                Intent intent = new Intent(this, MainActivity.class);
                                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                                startActivity(intent);
                                finish();
                            });
                });
    }

    /**
     * Creates a resized Base64-encoded JPEG representation of a bitmap.
     *
     * @param bitmap source profile image
     * @return Base64-encoded preview image
     */
    private String encodeImage(Bitmap bitmap) {
        int previewWidth = 150;
        int previewHeight = bitmap.getHeight() * previewWidth / Math.max(bitmap.getWidth(), 1);
        Bitmap previewBitmap = Bitmap.createScaledBitmap(bitmap, previewWidth, previewHeight, false);
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        previewBitmap.compress(Bitmap.CompressFormat.JPEG, 50, output);
        return Base64.encodeToString(output.toByteArray(), Base64.DEFAULT);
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
     * Toggles the loading state of the registration controls.
     *
     * @param isLoading true to show loading UI, false to show registration controls
     */
    private void loading(boolean isLoading) {
        buttonSignUp.setVisibility(isLoading ? View.INVISIBLE : View.VISIBLE);
        progressBar.setVisibility(isLoading ? View.VISIBLE : View.INVISIBLE);
    }
}
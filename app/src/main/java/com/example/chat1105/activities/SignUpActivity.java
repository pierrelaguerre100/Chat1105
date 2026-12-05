package com.example.chat1105.activities;

import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.util.Base64;
import android.util.Patterns;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.chat1105.databinding.ActivitySignUpBinding;
import com.example.chat1105.utilites.Constants;
import com.example.chat1105.utilites.PreferenceManager;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import java.io.ByteArrayOutputStream;
import java.util.HashMap;

public class SignUpActivity extends AppCompatActivity {

    private ActivitySignUpBinding binding;

    private PreferenceManager preferenceManager;

    private String encodeImage;
    private FirebaseAuth firebaseAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivitySignUpBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        preferenceManager = new PreferenceManager(getApplicationContext());
        firebaseAuth = FirebaseAuth.getInstance();

        setListeners();
    }

    private void setListeners() {
        binding.textSignIn.setOnClickListener(v -> onBackPressed());
        binding.buttonSignUp.setOnClickListener(v ->{
            if(isValidateSignUpDetails()){
                signUp();
            }
        });
    }

    private void showToast(String message){
        Toast.makeText(getApplicationContext(), message, Toast.LENGTH_SHORT).show();
    }

    private void signUp(){
        loading(true);

        String name = binding.inputName.getText().toString().trim();
        String email = binding.inputEmail.getText().toString().trim();
        String password = binding.inputPassword.getText().toString();

        firebaseAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    if (!task.isSuccessful()) {
                        loading(false);
                        showToast(getErrorMessage(task.getException()));
                        return;
                    }

                    FirebaseUser firebaseUser = firebaseAuth.getCurrentUser();
                    if (firebaseUser == null) {
                        loading(false);
                        showToast("Account was created, but the signed-in user could not be loaded.");
                        return;
                    }

                    HashMap<String, String> user = new HashMap<>();
                    user.put(Constants.KEY_USER_ID, firebaseUser.getUid());
                    user.put(Constants.KEY_NAME, name);
                    user.put(Constants.KEY_EMAIL, email);
                    user.put(Constants.KEY_IMAGE, encodeImage == null ? "" : encodeImage);

                    FirebaseFirestore.getInstance()
                            .collection(Constants.KEY_COLLECTION_USERS)
                            .document(firebaseUser.getUid())
                            .set(user)
                            .addOnCompleteListener(this, profileTask -> {
                                loading(false);
                                if (!profileTask.isSuccessful()) {
                                    showToast("Your account was created, but your profile could not be saved: "
                                            + getErrorMessage(profileTask.getException()));
                                    return;
                                }
                                saveSession(firebaseUser, name, encodeImage);
                                openMainActivity();
                            });
                });
    }

    private String getErrorMessage(Exception exception) {
        return exception == null || exception.getMessage() == null
                ? "Please try again."
                : exception.getMessage();
    }

    private void saveSession(FirebaseUser user, String name, String image) {
        preferenceManager.putBoolean(Constants.KEY_IS_SIGNED_IN, true);
        preferenceManager.putString(Constants.KEY_USER_ID, user.getUid());
        preferenceManager.putString(Constants.KEY_EMAIL, user.getEmail());
        preferenceManager.putString(Constants.KEY_NAME, name);
        preferenceManager.putString(Constants.KEY_IMAGE, image == null ? "" : image);
    }

    private void openMainActivity() {
        Intent intent = new Intent(getApplicationContext(), MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
    }

    private String EncodeImage(Bitmap bitmap){
        int previewWidth =150;
        int previewwHeight = bitmap.getHeight()*previewWidth / bitmap.getWidth();

        Bitmap previewBitmap = Bitmap.createScaledBitmap(bitmap, previewWidth, previewwHeight, false);
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        previewBitmap.compress(Bitmap.CompressFormat.JPEG, 50, byteArrayOutputStream);

        byte[] bytes = byteArrayOutputStream.toByteArray();
        return Base64.encodeToString(bytes, Base64.DEFAULT);
    }
    private boolean isValidateSignUpDetails(){
        if(binding.inputName.getText().toString().trim().isEmpty()){
            showToast("Please Enter your Name");
            return false;
        } else if (binding.inputEmail.getText().toString().trim().isEmpty()){
            showToast("Please Enter your Email");
            return false;
        } else if (!Patterns.EMAIL_ADDRESS.matcher(binding.inputEmail.getText().toString()).matches()){
            showToast("Please Enter your valid Email");
            return false;
        } else if (binding.inputPassword.getText().toString().isEmpty()){
            showToast("Please enter a password");
            return false;
        } else if (binding.inputPassword.getText().length() < 6) {
            showToast("Password must be at least 6 characters");
            return false;
        } else if (binding.inputConfirmPassword.getText().toString().isEmpty()){
            showToast("Please confirm your password");
            return false;
        } else if (!binding.inputPassword.getText().toString()
                .equals(binding.inputConfirmPassword.getText().toString())){
            showToast("Password and Confirm password must be the same");
            return false;
        }else {
            return true;
        }
    }

    private void loading(boolean isLoading){
        if(isLoading){
            binding.buttonSignUp.setVisibility(View.INVISIBLE);
            binding.progressBar.setVisibility(View.VISIBLE);
        } else{
            binding.progressBar.setVisibility(View.INVISIBLE);
            binding.buttonSignUp.setVisibility(View.VISIBLE);
        }
    }


}
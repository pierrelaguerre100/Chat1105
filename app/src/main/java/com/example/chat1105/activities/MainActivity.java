package com.example.chat1105.activities;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.util.Base64;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.chat1105.R;
import com.example.chat1105.adapters.ConversationAdapter;
import com.example.chat1105.firebase.MessagingService;
import com.example.chat1105.models.Conversation;
import com.example.chat1105.utilites.Constants;
import com.example.chat1105.utilites.PreferenceManager;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity implements ConversationAdapter.Listener {
    private PreferenceManager preferenceManager;
    private FirebaseFirestore database;
    private final List<Conversation> conversations = new ArrayList<>();
    private ConversationAdapter adapter;
    private ListenerRegistration conversationsListener;
    private RecyclerView conversationsRecyclerView;
    private TextView textEmpty;
    private ActivityResultLauncher<String> profileImagePicker;

    /**
     * Initializes the main screen and loads conversations and profile information.
     *
     * @param savedInstanceState previously saved activity state, if any
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        preferenceManager = new PreferenceManager(getApplicationContext());
        database = FirebaseFirestore.getInstance();

        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            signOut();
            return;
        }

        conversationsRecyclerView = findViewById(R.id.conversationsRecyclerView);
        textEmpty = findViewById(R.id.textEmpty);
        adapter = new ConversationAdapter(conversations, this);
        conversationsRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        conversationsRecyclerView.setAdapter(adapter);

        FloatingActionButton buttonNewChat = findViewById(R.id.buttonNewChat);
        buttonNewChat.setOnClickListener(v -> startActivity(new Intent(this, SearchUserActivity.class)));
        findViewById(R.id.textLogout).setOnClickListener(v -> signOut());
        profileImagePicker = registerForActivityResult(
                new ActivityResultContracts.GetContent(),
                this::onProfileImageSelected);

        loadCurrentUserProfile();
        loadConversations();
        MessagingService.updateFcmToken();
        requestNotificationPermission();
    }

    /** Loads the signed-in user's conversations from Firestore. */
    private void loadConversations() {
        String userId = preferenceManager.getString(Constants.KEY_USER_ID);
        conversationsListener = database.collection(Constants.KEY_COLLECTION_CONVERSATIONS)
                .whereArrayContains("participants", userId)
                .orderBy(Constants.KEY_TIMESTAMP, Query.Direction.DESCENDING)
                .addSnapshotListener((value, error) -> {
                    if (error != null || value == null) return;
                    conversations.clear();
                    for (var document : value.getDocuments()) {
                        Conversation conversation = new Conversation();
                        conversation.setConversationId(document.getId());
                        conversation.setParticipant1(document.getString(Constants.KEY_PARTICIPANT_1));
                        conversation.setParticipant2(document.getString(Constants.KEY_PARTICIPANT_2));
                        conversation.setLastMessage(document.getString(Constants.KEY_LAST_MESSAGE));
                        Long timestamp = document.getLong(Constants.KEY_TIMESTAMP);
                        conversation.setTimestamp(timestamp == null ? 0L : timestamp);
                        String otherId = userId.equals(conversation.getParticipant1())
                                ? conversation.getParticipant2() : conversation.getParticipant1();
                        if (otherId == null || otherId.isEmpty()) continue;

                        conversation.setParticipantName("Chat");
                        loadParticipantName(conversation, otherId);
                        conversations.add(conversation);
                    }
                    adapter.notifyDataSetChanged();
                    textEmpty.setVisibility(conversations.isEmpty() ? View.VISIBLE : View.GONE);
                });
    }

    /**
     * Loads the display name and image for a conversation participant.
     *
     * @param conversation conversation being populated
     * @param otherId identifier of the other participant
     */
    private void loadParticipantName(Conversation conversation, String otherId) {
        database.collection(Constants.KEY_COLLECTION_USERS).document(otherId).get()
                .addOnSuccessListener(document -> {
                    if (document.exists()) {
                        String name = document.getString(Constants.KEY_NAME);
                        conversation.setParticipantName(name == null ? document.getString(Constants.KEY_EMAIL) : name);
                        conversation.setParticipantImage(document.getString(Constants.KEY_IMAGE));
                        adapter.notifyDataSetChanged();
                    }
                });
    }

    /** Signs out the Firebase user and clears saved sign-in preferences. */
    private void signOut() {
        if (conversationsListener != null) conversationsListener.remove();
        FirebaseAuth.getInstance().signOut();
        preferenceManager.putBoolean(Constants.KEY_IS_SIGNED_IN, false);
        preferenceManager.putString(Constants.KEY_USER_ID, "");
        preferenceManager.putString(Constants.KEY_EMAIL, "");
        preferenceManager.putString(Constants.KEY_NAME, "");
        preferenceManager.putString(Constants.KEY_IMAGE, "");
        Intent intent = new Intent(this, SignInActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    /** Removes the conversations Firestore listener when the activity is destroyed. */
    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (conversationsListener != null) conversationsListener.remove();
    }

    /**
     * Opens the chat selected from the conversation list.
     *
     * @param conversation the selected conversation
     */
    @Override
    public void onConversationClicked(Conversation conversation) {
        Intent intent = new Intent(this, ChatActivity.class);
        intent.putExtra(Constants.KEY_CONVERSATION_ID, conversation.getConversationId());
        intent.putExtra(Constants.KEY_RECEIVER_ID, preferenceManager.getString(Constants.KEY_USER_ID).equals(conversation.getParticipant1())
                ? conversation.getParticipant2() : conversation.getParticipant1());
        intent.putExtra(Constants.KEY_NAME, conversation.getParticipantName());
        intent.putExtra(Constants.KEY_IMAGE, conversation.getParticipantImage());
        startActivity(intent);
    }

    /** Requests notification permission on Android versions that require runtime authorization. */
    private void requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.POST_NOTIFICATIONS}, 101);
            }
        }
    }

    /**
     * Handles the result of the notification permission request.
     *
     * @param requestCode requested permission code
     * @param permissions requested permission names
     * @param grantResults permission grant or denial results
     */
    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 101) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                MessagingService.updateFcmToken();
            }
        }
    }

    /** Loads and displays the signed-in user's profile details. */
    private void loadCurrentUserProfile() {
        TextView fallbackAvatar = findViewById(R.id.textCurrentUserAvatar);
        ImageView profileImage = findViewById(R.id.imageCurrentUserProfile);

        String name = preferenceManager.getString(Constants.KEY_NAME);
        String fallbackInitial = name == null || name.trim().isEmpty()
                ? "U" : name.trim().substring(0, 1).toUpperCase();
        fallbackAvatar.setText(fallbackInitial);
        View.OnClickListener openImagePicker = v -> {
            if (profileImagePicker != null) profileImagePicker.launch("image/*");
        };
        fallbackAvatar.setOnClickListener(openImagePicker);
        profileImage.setOnClickListener(openImagePicker);

        String storedImage = preferenceManager.getString(Constants.KEY_IMAGE);
        if (storedImage != null && !storedImage.isEmpty()) {
            displayCurrentUserImage(profileImage, fallbackAvatar, storedImage);
        }

        String userId = preferenceManager.getString(Constants.KEY_USER_ID);
        if (userId == null || userId.isEmpty()) return;

        database.collection(Constants.KEY_COLLECTION_USERS).document(userId).get()
                .addOnSuccessListener(document -> {
                    if (!document.exists()) return;
                    String userName = document.getString(Constants.KEY_NAME);
                    String image = document.getString(Constants.KEY_IMAGE);

                    if (userName != null && !userName.isEmpty()) {
                        fallbackAvatar.setText(userName.trim().substring(0, 1).toUpperCase());
                    }
                    if (image != null && !image.isEmpty()) {
                        displayCurrentUserImage(profileImage, fallbackAvatar, image);
                    }
                });
    }

    /**
     * Decodes a Base64 profile image and updates the profile image views.
     *
     * @param profileImage image view that displays the profile image
     * @param fallbackAvatar text view used as a fallback avatar
     * @param encodedImage Base64-encoded profile image
     */
    private void displayCurrentUserImage(ImageView profileImage, TextView fallbackAvatar, String encodedImage) {
        try {
            byte[] bytes = Base64.decode(encodedImage, Base64.DEFAULT);
            Bitmap bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
            if (bitmap != null) {
                profileImage.setImageBitmap(bitmap);
                profileImage.setVisibility(View.VISIBLE);
                fallbackAvatar.setVisibility(View.GONE);
            }
        } catch (IllegalArgumentException ignored) {
            // Keep the initial-based fallback avatar.
        }
    }

    /**
     * Resizes and saves a profile image selected by the user.
     *
     * @param uri URI of the selected image
     */
    @SuppressLint("ThreadConstraint")
    private void onProfileImageSelected(Uri uri) {
        if (uri == null) return;

        try (InputStream inputStream = getContentResolver().openInputStream(uri)) {
            Bitmap bitmap = BitmapFactory.decodeStream(inputStream);
            if (bitmap == null) {
                Toast.makeText(this, "Could not load that image", Toast.LENGTH_SHORT).show();
                return;
            }

            int previewWidth = 150;
            int previewHeight = bitmap.getHeight() * previewWidth / Math.max(bitmap.getWidth(), 1);
            if (previewHeight < 1) previewHeight = 1;
            Bitmap previewBitmap = Bitmap.createScaledBitmap(bitmap, previewWidth, previewHeight, true);

            ByteArrayOutputStream output = new ByteArrayOutputStream();
            previewBitmap.compress(Bitmap.CompressFormat.JPEG, 50, output);
            String encodedImage = Base64.encodeToString(output.toByteArray(), Base64.DEFAULT);

            ImageView profileImage = findViewById(R.id.imageCurrentUserProfile);
            TextView fallbackAvatar = findViewById(R.id.textCurrentUserAvatar);
            profileImage.setImageBitmap(previewBitmap);
            profileImage.setVisibility(View.VISIBLE);
            fallbackAvatar.setVisibility(View.GONE);

            String userId = preferenceManager.getString(Constants.KEY_USER_ID);
            if (FirebaseAuth.getInstance().getCurrentUser() != null) {
                userId = FirebaseAuth.getInstance().getCurrentUser().getUid();
            }
            if (userId == null || userId.isEmpty()) {
                Toast.makeText(this, "Could not update profile", Toast.LENGTH_SHORT).show();
                return;
            }

            preferenceManager.putString(Constants.KEY_IMAGE, encodedImage);
            database.collection(Constants.KEY_COLLECTION_USERS).document(userId)
                    .update(Constants.KEY_IMAGE, encodedImage)
                    .addOnSuccessListener(unused ->
                            Toast.makeText(this, "Profile image updated", Toast.LENGTH_SHORT).show())
                    .addOnFailureListener(error ->
                            Toast.makeText(this, "Failed to update profile image", Toast.LENGTH_SHORT).show());
        } catch (Exception exception) {
            Toast.makeText(this, "Could not load that image", Toast.LENGTH_SHORT).show();
        }
    }
}
package com.example.chat1105.activities;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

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
        loadConversations();
        MessagingService.updateFcmToken();
        requestNotificationPermission();
    }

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

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (conversationsListener != null) conversationsListener.remove();
    }

    @Override
    public void onConversationClicked(Conversation conversation) {
        Intent intent = new Intent(this, ChatActivity.class);
        intent.putExtra(Constants.KEY_CONVERSATION_ID, conversation.getConversationId());
        intent.putExtra(Constants.KEY_RECEIVER_ID, preferenceManager.getString(Constants.KEY_USER_ID).equals(conversation.getParticipant1())
                ? conversation.getParticipant2() : conversation.getParticipant1());
        intent.putExtra(Constants.KEY_NAME, conversation.getParticipantName());
        startActivity(intent);
    }

    private void requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.POST_NOTIFICATIONS}, 101);
            }
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 101) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                MessagingService.updateFcmToken();
            }
        }
    }
}
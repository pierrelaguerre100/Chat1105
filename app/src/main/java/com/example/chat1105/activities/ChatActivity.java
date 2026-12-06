package com.example.chat1105.activities;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.KeyEvent;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.chat1105.R;
import com.example.chat1105.adapters.MessageAdapter;
import com.example.chat1105.models.ChatMessage;
import com.example.chat1105.utilites.Constants;
import com.example.chat1105.utilites.PreferenceManager;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;

public class ChatActivity extends AppCompatActivity {
    private PreferenceManager preferenceManager;
    private final List<ChatMessage> messages = new ArrayList<>();
    private MessageAdapter adapter;
    private RecyclerView chatRecyclerView;
    private EditText inputMessage;
    private String chatId;
    private String receiverId;
    private ListenerRegistration firestoreMessagesListener;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat);
        preferenceManager = new PreferenceManager(getApplicationContext());

        receiverId = getIntent().getStringExtra(Constants.KEY_RECEIVER_ID);
        String name = getIntent().getStringExtra(Constants.KEY_NAME);
        TextView textName = findViewById(R.id.textName);
        chatRecyclerView = findViewById(R.id.chatRecyclerView);
        inputMessage = findViewById(R.id.inputMessage);
        textName.setText(name == null || name.isEmpty() ? "Chat" : name);
        findViewById(R.id.textBack).setOnClickListener(v -> finish());
        findViewById(R.id.buttonSend).setOnClickListener(v -> sendMessage());

        inputMessage.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEND || (event != null && event.getAction() == KeyEvent.ACTION_DOWN && event.getKeyCode() == KeyEvent.KEYCODE_ENTER)) {
                sendMessage();
                return true;
            }
            return false;
        });

        String senderId = preferenceManager.getString(Constants.KEY_USER_ID);
        if (TextUtils.isEmpty(senderId)) {
            Toast.makeText(this, "Please sign in again", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        String existingChatId = getIntent().getStringExtra(Constants.KEY_CONVERSATION_ID);
        if (existingChatId != null && !existingChatId.isEmpty()) {
            chatId = existingChatId;
        } else if (!TextUtils.isEmpty(receiverId)) {
            chatId = createChatId(senderId, receiverId);
        } else {
            Toast.makeText(this, "This chat has no recipient", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        adapter = new MessageAdapter(messages, senderId);
        chatRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        chatRecyclerView.setAdapter(adapter);

        createOrUpdateConversation(senderId);
        listenForMessages();
    }

    private String createChatId(String first, String second) {
        if (first.compareTo(second) < 0) return first + "_" + second;
        return second + "_" + first;
    }

    private void createOrUpdateConversation(String senderId) {
        if (TextUtils.isEmpty(receiverId)) return;
        HashMap<String, Object> conversation = new HashMap<>();
        conversation.put(Constants.KEY_PARTICIPANT_1, senderId);
        conversation.put(Constants.KEY_PARTICIPANT_2, receiverId);
        conversation.put("participants", Arrays.asList(senderId, receiverId));
        conversation.put(Constants.KEY_TIMESTAMP, System.currentTimeMillis());

        FirebaseFirestore.getInstance().collection(Constants.KEY_COLLECTION_CONVERSATIONS)
                .document(chatId).set(conversation, com.google.firebase.firestore.SetOptions.merge());
    }

    private void listenForMessages() {
        firestoreMessagesListener = FirebaseFirestore.getInstance()
                .collection(Constants.KEY_COLLECTION_MESSAGES)
                .whereEqualTo(Constants.KEY_CHAT_ID, chatId)
                 .addSnapshotListener((value, error) -> {
                    if (error != null) {
                        Toast.makeText(ChatActivity.this, "Could not load messages: " + error.getMessage(), Toast.LENGTH_LONG).show();
                        return;
                    }
                    if (value == null) return;
                    messages.clear();
                    for (var document : value.getDocuments()) {
                        String senderId = document.getString(Constants.KEY_SENDER_ID);
                        String receiverId = document.getString(Constants.KEY_RECEIVER_ID);
                        String text = document.getString(Constants.KEY_TEXT);
                        Long timestamp = document.getLong(Constants.KEY_TIMESTAMP);
                        if (senderId != null && receiverId != null && text != null) {
                            messages.add(new ChatMessage(senderId, receiverId, text,
                                    timestamp == null ? 0L : timestamp, chatId));
                        }
                    }
                    Collections.sort(messages, Comparator.comparingLong(ChatMessage::getTimestamp));
                    adapter.notifyDataSetChanged();
                    if (!messages.isEmpty()) chatRecyclerView.scrollToPosition(messages.size() - 1);
                });
    }

    private void sendMessage() {
        String text = inputMessage.getText().toString().trim();
        if (text.isEmpty()) return;
        String senderId = preferenceManager.getString(Constants.KEY_USER_ID);
        if (TextUtils.isEmpty(senderId) || TextUtils.isEmpty(receiverId)) {
            Toast.makeText(this, "Unable to send this message", Toast.LENGTH_SHORT).show();
            return;
        }

        long timestamp = System.currentTimeMillis();

        HashMap<String, Object> firestoreMessage = new HashMap<>();
        firestoreMessage.put(Constants.KEY_CHAT_ID, chatId);
        firestoreMessage.put(Constants.KEY_SENDER_ID, senderId);
        firestoreMessage.put(Constants.KEY_RECEIVER_ID, receiverId);
        firestoreMessage.put(Constants.KEY_TEXT, text);
        firestoreMessage.put(Constants.KEY_TIMESTAMP, timestamp);

        FirebaseFirestore.getInstance().collection(Constants.KEY_COLLECTION_MESSAGES)
                .add(firestoreMessage)
                .addOnSuccessListener(unused -> {
                    inputMessage.setText("");
                    HashMap<String, Object> updates = new HashMap<>();
                    updates.put(Constants.KEY_LAST_MESSAGE, text);
                    updates.put(Constants.KEY_TIMESTAMP, timestamp);
                    updates.put(Constants.KEY_PARTICIPANT_1,
                            senderId.compareTo(receiverId) < 0 ? senderId : receiverId);
                    updates.put(Constants.KEY_PARTICIPANT_2,
                            senderId.compareTo(receiverId) < 0 ? receiverId : senderId);
                    updates.put("participants", Arrays.asList(senderId, receiverId));
                    FirebaseFirestore.getInstance().collection(Constants.KEY_COLLECTION_CONVERSATIONS)
                            .document(chatId).set(updates, com.google.firebase.firestore.SetOptions.merge())
                            .addOnFailureListener(e -> Toast.makeText(ChatActivity.this,
                                    "Message sent, but conversation update failed: " + e.getMessage(),
                                    Toast.LENGTH_LONG).show());
                })
                .addOnFailureListener(e -> Toast.makeText(ChatActivity.this,
                        "Failed to send message: " + e.getMessage(), Toast.LENGTH_LONG).show());
    }

    @Override protected void onDestroy() {
        super.onDestroy();
        if (firestoreMessagesListener != null) firestoreMessagesListener.remove();
    }
}
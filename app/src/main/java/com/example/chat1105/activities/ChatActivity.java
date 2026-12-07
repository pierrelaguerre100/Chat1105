package com.example.chat1105.activities;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Base64;
import android.view.KeyEvent;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.chat1105.R;
import com.example.chat1105.adapters.MessageAdapter;
import com.example.chat1105.models.ChatMessage;
import com.example.chat1105.utilites.Constants;
import com.example.chat1105.utilites.PreferenceManager;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;
import com.google.firebase.firestore.WriteBatch;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;

public class ChatActivity extends AppCompatActivity {
    private final List<ChatMessage> messages = new ArrayList<>();
    private MessageAdapter adapter;
    private RecyclerView chatRecyclerView;
    private EditText inputMessage;
    private TextView buttonSend;
    private String chatId;
    private String receiverId;
    private String senderId;
    private ListenerRegistration firestoreMessagesListener;
    private boolean isSending;

    /**
     * Initializes the chat screen, recipient details, and message listeners.
     *
     * @param savedInstanceState previously saved activity state, if any
     */
    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat);
        PreferenceManager preferenceManager = new PreferenceManager(getApplicationContext());

        receiverId = getIntent().getStringExtra(Constants.KEY_RECEIVER_ID);
        String name = getIntent().getStringExtra(Constants.KEY_NAME);
        TextView textName = findViewById(R.id.textName);
        chatRecyclerView = findViewById(R.id.chatRecyclerView);
        inputMessage = findViewById(R.id.inputMessage);
        buttonSend = findViewById(R.id.buttonSend);
        textName.setText(name == null || name.isEmpty() ? "Chat" : name);
        TextView chatAvatar = findViewById(R.id.textChatAvatar);
        ImageView chatProfileImage = findViewById(R.id.imageChatProfile);
        chatProfileImage.setClipToOutline(true);
        String fallbackInitial = name == null || name.trim().isEmpty() ? "C" : name.trim().substring(0, 1).toUpperCase();
        chatAvatar.setText(fallbackInitial);

        String image = getIntent().getStringExtra(Constants.KEY_IMAGE);
        if (!TextUtils.isEmpty(image)) {
            displayProfileImage(chatProfileImage, chatAvatar, image);
        } else if (!TextUtils.isEmpty(receiverId)) {
            FirebaseFirestore.getInstance().collection(Constants.KEY_COLLECTION_USERS)
                    .document(receiverId).get()
                    .addOnSuccessListener(document -> {
                        if (!document.exists()) return;
                        String storedImage = document.getString(Constants.KEY_IMAGE);
                        if (!TextUtils.isEmpty(storedImage)) {
                            displayProfileImage(chatProfileImage, chatAvatar, storedImage);
                        }
                    });
        }

        findViewById(R.id.textBack).setOnClickListener(v -> finish());
        buttonSend.setOnClickListener(v -> sendMessage());

        inputMessage.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEND
                    || (event != null && event.getAction() == KeyEvent.ACTION_DOWN
                    && event.getKeyCode() == KeyEvent.KEYCODE_ENTER)) {
                sendMessage();
                return true;
            }
            return false;
        });

        senderId = preferenceManager.getString(Constants.KEY_USER_ID);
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

    /**
     * Creates a stable chat identifier shared by both participants.
     *
     * @param first one participant identifier
     * @param second the other participant identifier
     * @return the combined, stable chat identifier
     */
    private String createChatId(String first, String second) {
        if (first.compareTo(second) < 0) return first + "_" + second;
        return second + "_" + first;
    }

    /**
     * Creates or updates the conversation record for the current chat.
     *
     * @param senderId identifier of the signed-in participant
     */
    private void createOrUpdateConversation(String senderId) {
        if (TextUtils.isEmpty(receiverId)) return;
        HashMap<String, Object> conversation = new HashMap<>();
        conversation.put("participant1",
                senderId.compareTo(receiverId) < 0 ? senderId : receiverId);
        conversation.put("participant2",
                senderId.compareTo(receiverId) < 0 ? receiverId : senderId);
        conversation.put("participants", Arrays.asList(senderId, receiverId));
        conversation.put(Constants.KEY_TIMESTAMP, System.currentTimeMillis());

        FirebaseFirestore.getInstance().collection(Constants.KEY_COLLECTION_CONVERSATIONS)
                .document(chatId).set(conversation, SetOptions.merge());
    }

    /** Listens for message documents and updates the RecyclerView when they change. */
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

                    LinkedHashMap<String, ChatMessage> uniqueMessages = new LinkedHashMap<>();
                    for (var document : value.getDocuments()) {
                        String messageSenderId = document.getString(Constants.KEY_SENDER_ID);
                        String messageReceiverId = document.getString(Constants.KEY_RECEIVER_ID);
                        String text = document.getString(Constants.KEY_TEXT);
                        Long timestamp = document.getLong(Constants.KEY_TIMESTAMP);
                        if (messageSenderId != null && messageReceiverId != null && text != null) {
                            uniqueMessages.put(document.getId(), new ChatMessage(messageSenderId,
                                    messageReceiverId, text, timestamp == null ? 0L : timestamp, chatId));
                        }
                    }

                    messages.clear();
                    messages.addAll(uniqueMessages.values());
                    messages.sort(Comparator.comparingLong(ChatMessage::getTimestamp));
                    adapter.notifyDataSetChanged();
                    if (!messages.isEmpty()) chatRecyclerView.scrollToPosition(messages.size() - 1);
                });
    }

    /** Validates the current input and sends a message through a Firestore batch write. */
    private void sendMessage() {
        if (isSending) return;

        String text = inputMessage.getText().toString().trim();
        if (text.isEmpty()) return;
        if (TextUtils.isEmpty(senderId) || TextUtils.isEmpty(receiverId)) {
            Toast.makeText(this, "Unable to send this message", Toast.LENGTH_SHORT).show();
            return;
        }

        isSending = true;
        buttonSend.setEnabled(false);
        inputMessage.setEnabled(false);
        inputMessage.setText("");

        long timestamp = System.currentTimeMillis();
        FirebaseFirestore database = FirebaseFirestore.getInstance();

        HashMap<String, Object> firestoreMessage = new HashMap<>();
        firestoreMessage.put(Constants.KEY_CHAT_ID, chatId);
        firestoreMessage.put(Constants.KEY_SENDER_ID, senderId);
        firestoreMessage.put(Constants.KEY_RECEIVER_ID, receiverId);
        firestoreMessage.put(Constants.KEY_TEXT, text);
        firestoreMessage.put(Constants.KEY_TIMESTAMP, timestamp);
        firestoreMessage.put("participants", Arrays.asList(senderId, receiverId));

        DocumentReference messageReference = database.collection(Constants.KEY_COLLECTION_MESSAGES)
                .document(senderId + "_" + timestamp);
        DocumentReference conversationReference = database.collection(Constants.KEY_COLLECTION_CONVERSATIONS)
                .document(chatId);

        HashMap<String, Object> conversationUpdates = new HashMap<>();
        conversationUpdates.put(Constants.KEY_LAST_MESSAGE, text);
        conversationUpdates.put(Constants.KEY_TIMESTAMP, timestamp);
        conversationUpdates.put("participant1",
                senderId.compareTo(receiverId) < 0 ? senderId : receiverId);
        conversationUpdates.put("participant2",
                senderId.compareTo(receiverId) < 0 ? receiverId : senderId);
        conversationUpdates.put("participants", Arrays.asList(senderId, receiverId));

        WriteBatch batch = database.batch();
        batch.set(messageReference, firestoreMessage);
        batch.set(conversationReference, conversationUpdates, SetOptions.merge());
        batch.commit()
                .addOnSuccessListener(unused -> resetSendState())
                .addOnFailureListener(e -> {
                    resetSendState();
                    inputMessage.setText(text);
                    Toast.makeText(ChatActivity.this,
                            "Failed to send message: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }

    /** Re-enables the message input and send controls after a send attempt completes. */
    private void resetSendState() {
        isSending = false;
        buttonSend.setEnabled(true);
        inputMessage.setEnabled(true);
        inputMessage.requestFocus();
    }

    /**
     * Decodes a Base64 profile image and replaces the fallback avatar when successful.
     *
     * @param imageView view that displays the decoded image
     * @param fallbackView text view used as the fallback avatar
     * @param encodedImage Base64-encoded image data
     */
    private void displayProfileImage(ImageView imageView, TextView fallbackView, String encodedImage) {
        try {
            byte[] bytes = Base64.decode(encodedImage, Base64.DEFAULT);
            Bitmap bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
            if (bitmap != null) {
                imageView.setImageBitmap(bitmap);
                imageView.setVisibility(android.view.View.VISIBLE);
                fallbackView.setVisibility(android.view.View.GONE);
            }
        } catch (IllegalArgumentException ignored) {
            // Keep the initial-based avatar when decoding fails.
        }
    }

    /** Removes the Firestore message listener when the activity is destroyed. */
    @Override protected void onDestroy() {
        super.onDestroy();
        if (firestoreMessagesListener != null) firestoreMessagesListener.remove();
    }
}

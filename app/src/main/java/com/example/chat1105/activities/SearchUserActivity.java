package com.example.chat1105.activities;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.chat1105.R;
import com.example.chat1105.adapters.UserAdapter;
import com.example.chat1105.models.User;
import com.example.chat1105.utilites.Constants;
import com.example.chat1105.utilites.PreferenceManager;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class SearchUserActivity extends AppCompatActivity implements UserAdapter.Listener {
    private final List<User> users = new ArrayList<>();
    private UserAdapter adapter;
    private EditText inputSearch;
    private RecyclerView usersRecyclerView;
    private ProgressBar progressBar;
    private TextView textEmpty;

    /**
     * Initializes the user search screen and its controls.
     *
     * @param savedInstanceState previously saved activity state, if any
     */
    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_search_user);

        inputSearch = findViewById(R.id.inputSearch);
        usersRecyclerView = findViewById(R.id.usersRecyclerView);
        progressBar = findViewById(R.id.progressBar);
        textEmpty = findViewById(R.id.textEmpty);

        adapter = new UserAdapter(users, this);
        usersRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        usersRecyclerView.setAdapter(adapter);

        findViewById(R.id.textBack).setOnClickListener(v -> finish());
        MaterialButton buttonSearch = findViewById(R.id.buttonSearch);
        buttonSearch.setOnClickListener(v -> search(inputSearch.getText().toString().trim()));
        inputSearch.setOnEditorActionListener((v, actionId, event) -> {
            search(inputSearch.getText().toString().trim());
            return true;
        });
    }

    /**
     * Searches Firestore for a user with the entered email address.
     *
     * @param email email address to search for
     */
    private void search(String email) {
        users.clear();
        adapter.notifyDataSetChanged();
        textEmpty.setVisibility(View.GONE);

        if (email.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            Toast.makeText(this, "Enter a valid email address", Toast.LENGTH_SHORT).show();
            return;
        }

        progressBar.setVisibility(View.VISIBLE);
        String normalizedEmail = email.toLowerCase(Locale.ROOT);
        FirebaseFirestore.getInstance().collection(Constants.KEY_COLLECTION_USERS)
                .get()
                .addOnCompleteListener(task -> {
                    progressBar.setVisibility(View.GONE);
                    if (!task.isSuccessful()) {
                        Toast.makeText(this, "Search failed: " + (task.getException() == null ? "Unknown error" : task.getException().getMessage()), Toast.LENGTH_LONG).show();
                        return;
                    }

                    String currentId = new PreferenceManager(getApplicationContext()).getString(Constants.KEY_USER_ID);
                    for (var document : task.getResult()) {
                        if (document.getId().equals(currentId)) continue;
                        String storedEmail = document.getString(Constants.KEY_EMAIL);
                        String normalizedStoredEmail = document.getString(Constants.KEY_EMAIL_LOWERCASE);
                        if (normalizedStoredEmail == null && storedEmail != null) {
                            normalizedStoredEmail = storedEmail.toLowerCase(Locale.ROOT);
                        }
                        if (normalizedStoredEmail != null && normalizedStoredEmail.equals(normalizedEmail)) {
                            User user = new User();
                            user.setUserId(document.getId());
                            user.setName(document.getString(Constants.KEY_NAME));
                            user.setEmail(storedEmail);
                            user.setImage(document.getString(Constants.KEY_IMAGE));
                            users.add(user);
                        }
                    }
                    adapter.notifyDataSetChanged();
                    textEmpty.setVisibility(users.isEmpty() ? View.VISIBLE : View.GONE);
                });
    }

    /**
     * Opens the chat screen for the selected user.
     *
     * @param user the selected user
     */
    @Override public void onUserClicked(User user) {
        Intent intent = new Intent(this, ChatActivity.class);
        intent.putExtra(Constants.KEY_RECEIVER_ID, user.getUserId());
        intent.putExtra(Constants.KEY_NAME, user.getName() == null ? user.getEmail() : user.getName());
        intent.putExtra(Constants.KEY_IMAGE, user.getImage());
        startActivity(intent);
        finish();
    }
}
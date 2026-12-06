package com.example.chat1105.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.chat1105.R;
import com.example.chat1105.models.User;

import java.util.List;

public class UserAdapter extends RecyclerView.Adapter<UserAdapter.ViewHolder> {
    public interface Listener { void onUserClicked(User user); }
    private final List<User> users;
    private final Listener listener;

    public UserAdapter(List<User> users, Listener listener) { this.users = users; this.listener = listener; }

    @NonNull @Override public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new ViewHolder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_user, parent, false));
    }
    @Override public void onBindViewHolder(@NonNull ViewHolder holder, int position) { holder.bind(users.get(position), listener); }
    @Override public int getItemCount() { return users.size(); }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView name, email, avatar;
        ViewHolder(@NonNull View itemView) {
            super(itemView); name = itemView.findViewById(R.id.textName); email = itemView.findViewById(R.id.textEmail); avatar = itemView.findViewById(R.id.textAvatar);
        }
        void bind(User user, Listener listener) {
            String displayName = user.getName() == null || user.getName().isEmpty() ? user.getEmail() : user.getName();
            name.setText(displayName); email.setText(user.getEmail());
            avatar.setText(displayName == null || displayName.isEmpty() ? "U" : displayName.substring(0, 1).toUpperCase());
            itemView.setOnClickListener(v -> listener.onUserClicked(user));
        }
    }
}


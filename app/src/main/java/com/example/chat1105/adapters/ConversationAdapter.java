package com.example.chat1105.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.chat1105.R;
import com.example.chat1105.models.Conversation;

import java.util.List;

public class ConversationAdapter extends RecyclerView.Adapter<ConversationAdapter.ViewHolder> {
    public interface Listener { void onConversationClicked(Conversation conversation); }
    private final List<Conversation> conversations;
    private final Listener listener;

    public ConversationAdapter(List<Conversation> conversations, Listener listener) {
        this.conversations = conversations;
        this.listener = listener;
    }

    @NonNull @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new ViewHolder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_conversation, parent, false));
    }

    @Override public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(conversations.get(position), listener);
    }

    @Override public int getItemCount() { return conversations.size(); }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView name, lastMessage, avatar;
        ViewHolder(@NonNull View itemView) {
            super(itemView);
            name = itemView.findViewById(R.id.textName);
            lastMessage = itemView.findViewById(R.id.textLastMessage);
            avatar = itemView.findViewById(R.id.textAvatar);
        }
        void bind(Conversation conversation, Listener listener) {
            String displayName = conversation.getParticipantName();
            name.setText(displayName == null || displayName.isEmpty() ? "Chat" : displayName);
            lastMessage.setText(conversation.getLastMessage() == null ? "" : conversation.getLastMessage());
            avatar.setText(displayName == null || displayName.isEmpty() ? "C" : displayName.substring(0, 1).toUpperCase());
            itemView.setOnClickListener(v -> listener.onConversationClicked(conversation));
        }
    }
}


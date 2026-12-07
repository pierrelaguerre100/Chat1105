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

/**
 * Adapter for displaying conversations in a list.
 */
public class ConversationAdapter extends RecyclerView.Adapter<ConversationAdapter.ViewHolder> {
    /**
     * Callback for handling selection of a conversation.
     *
     * @param conversation the selected conversation
     */
    public interface Listener { void onConversationClicked(Conversation conversation); }
    private final List<Conversation> conversations;
    private final Listener listener;

    /**
     * Creates a conversation adapter.
     *
     * @param conversations conversations to display
     * @param listener callback for conversation selections
     */
    public ConversationAdapter(List<Conversation> conversations, Listener listener) {
        this.conversations = conversations;
        this.listener = listener;
    }

    /**
     * Creates a view holder for a conversation row.
     *
     * @param parent the parent view group
     * @param viewType the requested view type
     * @return a newly created conversation view holder
     */
    @NonNull @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new ViewHolder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_conversation, parent, false));
    }

    /**
     * Binds a conversation to a view holder.
     *
     * @param holder the view holder to update
     * @param position the position of the conversation
     */
    @Override public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(conversations.get(position), listener);
    }

    /** @return the number of conversations */
    @Override public int getItemCount() { return conversations.size(); }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView name, lastMessage, avatar;
        /**
         * Creates a conversation view holder.
         *
         * @param itemView the inflated conversation row
         */
        ViewHolder(@NonNull View itemView) {
            super(itemView);
            name = itemView.findViewById(R.id.textName);
            lastMessage = itemView.findViewById(R.id.textLastMessage);
            avatar = itemView.findViewById(R.id.textAvatar);
        }
        /**
         * Displays conversation details and configures its click handler.
         *
         * @param conversation the conversation to display
         * @param listener callback for conversation selections
         */
        void bind(Conversation conversation, Listener listener) {
            String displayName = conversation.getParticipantName();
            name.setText(displayName == null || displayName.isEmpty() ? "Chat" : displayName);
            lastMessage.setText(conversation.getLastMessage() == null ? "" : conversation.getLastMessage());
            avatar.setText(displayName == null || displayName.isEmpty() ? "C" : displayName.substring(0, 1).toUpperCase());
            itemView.setOnClickListener(v -> listener.onConversationClicked(conversation));
        }
    }
}
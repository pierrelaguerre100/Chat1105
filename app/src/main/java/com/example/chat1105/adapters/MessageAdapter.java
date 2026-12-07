package com.example.chat1105.adapters;

import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.chat1105.R;
import com.example.chat1105.models.ChatMessage;

import java.util.List;

public class MessageAdapter extends RecyclerView.Adapter<MessageAdapter.ViewHolder> {
    private final List<ChatMessage> messages;
    private final String currentUserId;

    /**
     * Creates a message adapter.
     *
     * @param messages messages to display
     * @param currentUserId identifier of the signed-in user
     */
    public MessageAdapter(List<ChatMessage> messages, String currentUserId) { this.messages = messages; this.currentUserId = currentUserId; }

    /**
     * Creates a view holder for a message row.
     *
     * @param parent the parent view group
     * @param viewType the requested view type
     * @return a newly created message view holder
     */
    @NonNull @Override public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new ViewHolder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_message, parent, false));
    }

    /**
     * Binds a message to a view holder.
     *
     * @param holder the view holder to update
     * @param position the position of the message
     */
    @Override public void onBindViewHolder(@NonNull ViewHolder holder, int position) { holder.bind(messages.get(position), currentUserId); }

    /** @return the number of messages */
    @Override public int getItemCount() { return messages.size(); }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView message;
        /**
         * Creates a message view holder.
         *
         * @param itemView the inflated message row
         */
        ViewHolder(@NonNull View itemView) { super(itemView); message = itemView.findViewById(R.id.textMessage); }

        /**
         * Displays a message and aligns it according to whether it was sent or received.
         *
         * @param chatMessage the message to display
         * @param currentUserId identifier of the signed-in user
         */
        void bind(ChatMessage chatMessage, String currentUserId) {
            message.setText(chatMessage.getText());
            boolean isSent = currentUserId.equals(chatMessage.getSenderId());
            FrameLayout.LayoutParams params = (FrameLayout.LayoutParams) message.getLayoutParams();
            params.gravity = isSent ? Gravity.END : Gravity.START;
            message.setLayoutParams(params);
            message.setBackgroundResource(isSent ? R.drawable.background_sent_message : R.drawable.background_received_message);
            message.setTextColor(ContextCompat.getColor(message.getContext(), isSent ? R.color.white : R.color.primary_text));
        }
    }
}
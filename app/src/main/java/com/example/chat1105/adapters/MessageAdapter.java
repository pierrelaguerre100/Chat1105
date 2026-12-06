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

    public MessageAdapter(List<ChatMessage> messages, String currentUserId) { this.messages = messages; this.currentUserId = currentUserId; }

    @NonNull @Override public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new ViewHolder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_message, parent, false));
    }
    @Override public void onBindViewHolder(@NonNull ViewHolder holder, int position) { holder.bind(messages.get(position), currentUserId); }
    @Override public int getItemCount() { return messages.size(); }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView message;
        ViewHolder(@NonNull View itemView) { super(itemView); message = itemView.findViewById(R.id.textMessage); }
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


package com.example.chat1105.models;

/**
 * Represents a chat message in the system, containing sender and receiver information,
 * the message text, a timestamp, and the associated chat identifier.
 */
public class ChatMessage {
    private String senderId;
    private String receiverId;
    private String text;
    private long timestamp;
    private String chatId;

    /** Creates a chat message with no initially assigned fields. */
    public ChatMessage() {}

    /**
     * Creates a chat message with sender, recipient, text, timestamp, and chat identifiers.
     *
     * @param senderId identifier of the sender
     * @param receiverId identifier of the receiver
     * @param text message contents
     * @param timestamp time the message was sent
     * @param chatId identifier of the chat
     */
    public ChatMessage(String senderId, String receiverId, String text, long timestamp, String chatId) {
        this.senderId = senderId;
        this.receiverId = receiverId;
        this.text = text;
        this.timestamp = timestamp;
        this.chatId = chatId;
    }

    /** @return the sender identifier */
    public String getSenderId() { return senderId; }
    /** @param senderId the sender identifier to assign */
    public void setSenderId(String senderId) { this.senderId = senderId; }

    /** @return the receiver identifier */
    public String getReceiverId() { return receiverId; }
    /** @param receiverId the receiver identifier to assign */
    public void setReceiverId(String receiverId) { this.receiverId = receiverId; }

    /** @return the message text */
    public String getText() { return text; }
    /** @param text the message text to assign */
    public void setText(String text) { this.text = text; }

    /** @return the message timestamp */
    public long getTimestamp() { return timestamp; }
    /** @param timestamp the message timestamp to assign */
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }

    /** @return the chat identifier */
    public String getChatId() { return chatId; }
    /** @param chatId the chat identifier to assign */
    public void setChatId(String chatId) { this.chatId = chatId; }
}
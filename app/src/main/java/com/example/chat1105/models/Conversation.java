package com.example.chat1105.models;

public class Conversation {
    private String conversationId;
    private String participant1;
    private String participant2;
    private String participantName;
    private String participantImage;
    private String lastMessage;
    private long timestamp;

    public String getConversationId() { return conversationId; }
    public void setConversationId(String conversationId) { this.conversationId = conversationId; }
    public String getParticipant1() { return participant1; }
    public void setParticipant1(String participant1) { this.participant1 = participant1; }
    public String getParticipant2() { return participant2; }
    public void setParticipant2(String participant2) { this.participant2 = participant2; }
    public String getParticipantName() { return participantName; }
    public void setParticipantName(String participantName) { this.participantName = participantName; }
    public String getParticipantImage() { return participantImage; }
    public void setParticipantImage(String participantImage) { this.participantImage = participantImage; }
    public String getLastMessage() { return lastMessage; }
    public void setLastMessage(String lastMessage) { this.lastMessage = lastMessage; }
    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }
}


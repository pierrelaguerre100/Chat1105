package com.example.chat1105.models;

public class Conversation {
    private String conversationId;
    private String participant1;
    private String participant2;
    private String participantName;
    private String participantImage;
    private String lastMessage;
    private long timestamp;

    /** @return the conversation document identifier */
    public String getConversationId() { return conversationId; }
    /** @param conversationId the conversation identifier to assign */
    public void setConversationId(String conversationId) { this.conversationId = conversationId; }

    /** @return the first participant identifier */
    public String getParticipant1() { return participant1; }
    /** @param participant1 the first participant identifier to assign */
    public void setParticipant1(String participant1) { this.participant1 = participant1; }

    /** @return the second participant identifier */
    public String getParticipant2() { return participant2; }
    /** @param participant2 the second participant identifier to assign */
    public void setParticipant2(String participant2) { this.participant2 = participant2; }

    /** @return the displayed name of the other participant */
    public String getParticipantName() { return participantName; }
    /** @param participantName the participant display name to assign */
    public void setParticipantName(String participantName) { this.participantName = participantName; }

    /** @return the encoded profile image of the other participant */
    public String getParticipantImage() { return participantImage; }
    /** @param participantImage the encoded participant image to assign */
    public void setParticipantImage(String participantImage) { this.participantImage = participantImage; }

    /** @return the latest message text */
    public String getLastMessage() { return lastMessage; }
    /** @param lastMessage the latest message text to assign */
    public void setLastMessage(String lastMessage) { this.lastMessage = lastMessage; }

    /** @return the conversation's latest update timestamp */
    public long getTimestamp() { return timestamp; }
    /** @param timestamp the latest update timestamp to assign */
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }
}
package com.stratex.queuecare;

public class PatientChat {
    private String chatId;
    private String patientName;
    private String lastMessage;
    private String time;
    private boolean hasUnread;
    private String otherUserId;
    private String profilePictureUrl;

    public PatientChat() {
        // Required for Firebase
    }

    public PatientChat(String patientName, String lastMessage, String time, boolean hasUnread) {
        this.patientName = patientName;
        this.lastMessage = lastMessage;
        this.time = time;
        this.hasUnread = hasUnread;
    }

    public String getChatId() { return chatId; }
    public void setChatId(String chatId) { this.chatId = chatId; }

    public String getPatientName() { return patientName; }
    public void setPatientName(String patientName) { this.patientName = patientName; }

    public String getLastMessage() { return lastMessage; }
    public void setLastMessage(String lastMessage) { this.lastMessage = lastMessage; }

    public String getTime() { return time; }
    public void setTime(String time) { this.time = time; }

    public boolean hasUnread() { return hasUnread; }
    public void setHasUnread(boolean hasUnread) { this.hasUnread = hasUnread; }

    public String getOtherUserId() { return otherUserId; }
    public void setOtherUserId(String otherUserId) { this.otherUserId = otherUserId; }

    public String getProfilePictureUrl() { return profilePictureUrl; }
    public void setProfilePictureUrl(String profilePictureUrl) { this.profilePictureUrl = profilePictureUrl; }
}

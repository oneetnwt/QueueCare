package com.stratex.queuecare.models;

public class Announcement {
    private String id;
    private String title;
    private String content;
    private String date;
    private long expiryTimestamp;

    public Announcement() {
        // Required for Firebase
    }

    public Announcement(String title, String content, String date) {
        this.title = title;
        this.content = content;
        this.date = date;
        this.expiryTimestamp = 0;
    }

    public Announcement(String title, String content, String date, long expiryTimestamp) {
        this.title = title;
        this.content = content;
        this.date = date;
        this.expiryTimestamp = expiryTimestamp;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTitle() { return title; }
    public String getContent() { return content; }
    public String getDate() { return date; }
    public long getExpiryTimestamp() { return expiryTimestamp; }
}

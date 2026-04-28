package com.stratex.queuecare.models;

public class Appointment {
    private String id;
    private String userId;
    private String serviceName;
    private String patientName;
    private String date;
    private String time;
    private String status;

    public Appointment() {
        // Required for Firebase
    }

    public Appointment(String serviceName, String date, String time, String status) {
        this.serviceName = serviceName;
        this.date = date;
        this.time = time;
        this.status = status;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getServiceName() { return serviceName; }
    public void setServiceName(String serviceName) { this.serviceName = serviceName; }

    public String getPatientName() { return patientName; }
    public void setPatientName(String patientName) { this.patientName = patientName; }
    
    public String getDate() { return date; }
    public void setDate(String date) { this.date = date; }
    
    public String getTime() { return time; }
    public void setTime(String time) { this.time = time; }
    
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}

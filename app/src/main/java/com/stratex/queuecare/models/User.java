package com.stratex.queuecare.models;

public class User {
    public static final String ROLE_USER = "user";
    public static final String ROLE_MEDICAL_WORKER = "medical_worker";

    private String uid;
    private String firstName;
    private String lastName;
    private String email;
    private String gender;
    private String birthday;
    private String phoneNumber;
    private String profilePictureUrl;
    private String role; // ROLE_USER or ROLE_MEDICAL_WORKER
    private String philhealthId; // Optional

    public User() {
        // Default constructor required for calls to DataSnapshot.getValue(User.class)
    }

    public User(String uid, String firstName, String lastName, String email) {
        this.uid = uid;
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email;
        this.role = ROLE_USER; // Default role
    }

    // Getters and Setters
    public String getUid() { return uid; }
    public void setUid(String uid) { this.uid = uid; }

    public String getFirstName() { return firstName; }
    public void setFirstName(String firstName) { this.firstName = firstName; }

    public String getLastName() { return lastName; }
    public void setLastName(String lastName) { this.lastName = lastName; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getGender() { return gender; }
    public void setGender(String gender) { this.gender = gender; }

    public String getBirthday() { return birthday; }
    public void setBirthday(String birthday) { this.birthday = birthday; }

    public String getPhoneNumber() { return phoneNumber; }
    public void setPhoneNumber(String phoneNumber) { this.phoneNumber = phoneNumber; }

    public String getProfilePictureUrl() { return profilePictureUrl; }
    public void setProfilePictureUrl(String profilePictureUrl) { this.profilePictureUrl = profilePictureUrl; }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }

    public String getPhilhealthId() { return philhealthId; }
    public void setPhilhealthId(String philhealthId) { this.philhealthId = philhealthId; }
}

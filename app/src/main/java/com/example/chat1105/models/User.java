package com.example.chat1105.models;

public class User {
    private String userId;
    private String name;
    private String email;
    private String username;
    private String image;

    public User() {}

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getImage() { return image; }
    public void setImage(String image) { this.image = image; }
}


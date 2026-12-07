package com.example.chat1105.models;

/**
 * Represents a user in the system with their associated properties.
 */
public class User {
    private String userId;
    private String name;
    private String email;
    private String username;
    private String image;

    /** Creates a user with no initially assigned fields. */
    public User() {}

    /** @return the unique user identifier */
    public String getUserId() { return userId; }

    /** @param userId the unique user identifier to assign */
    public void setUserId(String userId) { this.userId = userId; }

    /** @return the user's display name */
    public String getName() { return name; }

    /** @param name the display name to assign */
    public void setName(String name) { this.name = name; }

    /** @return the user's email address */
    public String getEmail() { return email; }

    /** @param email the email address to assign */
    public void setEmail(String email) { this.email = email; }

    /** @return the username */
    public String getUsername() { return username; }

    /** @param username the username to assign */
    public void setUsername(String username) { this.username = username; }

    /** @return the user's encoded profile image */
    public String getImage() { return image; }

    /** @param image the encoded profile image to assign */
    public void setImage(String image) { this.image = image; }
}
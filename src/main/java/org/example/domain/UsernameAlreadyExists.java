package org.example.domain;

/** Thrown when a username is already taken. */
public class UsernameAlreadyExists extends RuntimeException {
    public UsernameAlreadyExists(String username) {
        super("username already exists: " + username);
    }
}

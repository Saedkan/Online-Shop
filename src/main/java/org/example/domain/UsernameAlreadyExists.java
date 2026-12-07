package org.example.domain;

public class UsernameAlreadyExists extends RuntimeException {
    public UsernameAlreadyExists(String username) {
        super("username already exists: " + username);
    }
}

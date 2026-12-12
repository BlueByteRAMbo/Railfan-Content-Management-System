package com.railfan.archive.exception;

public class RegistrationClosedException extends RuntimeException {
    public RegistrationClosedException() {
        super("Registration is closed on this server");
    }
}

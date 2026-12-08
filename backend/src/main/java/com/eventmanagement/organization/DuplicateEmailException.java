package com.eventmanagement.organization;

public class DuplicateEmailException extends RuntimeException {
    public DuplicateEmailException() { super("Email is already registered"); }
}

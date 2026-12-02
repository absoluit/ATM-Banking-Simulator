package com.example.atmbankingsimulator.service;

public class AtmException extends Exception {
    public AtmException(String message) { super(message); }
    public AtmException(String message, Throwable cause) { super(message, cause); }
}

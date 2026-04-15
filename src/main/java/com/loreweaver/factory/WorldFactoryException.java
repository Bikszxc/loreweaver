package com.loreweaver.factory;

/**
 * Exception thrown during world factory processing.
 */
public class WorldFactoryException extends Exception {
    public WorldFactoryException(String message) { super(message); }
    public WorldFactoryException(String message, Throwable cause) { super(message, cause); }
}

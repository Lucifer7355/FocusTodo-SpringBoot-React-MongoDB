package com.clevertap.todo.document;

/**
 * Todo priority levels. Stored as enums (string) in MongoDB for readability
 * and queryability without magic numbers.
 */
public enum Priority {
    LOW,
    MEDIUM,
    HIGH,
    URGENT
}

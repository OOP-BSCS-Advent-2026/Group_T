package com.pms.pms.utils;

public final class PropertyConflictException extends RuntimeException {
    public PropertyConflictException() {
        super("This property has changed since you opened it. Reload it before trying again.");
    }
}

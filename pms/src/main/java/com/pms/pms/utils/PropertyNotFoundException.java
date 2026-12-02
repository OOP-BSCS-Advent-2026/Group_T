package com.pms.pms.utils;

public final class PropertyNotFoundException extends RuntimeException {
    public PropertyNotFoundException() {
        super("This property no longer exists. Return to the property list and try again.");
    }
}

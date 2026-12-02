package com.outpick.domain.notification.service;

public record AdminWorkChanged(Type type) {
    public enum Type {
        OPERATING_REVIEW, PLACE_REPORT
    }
}

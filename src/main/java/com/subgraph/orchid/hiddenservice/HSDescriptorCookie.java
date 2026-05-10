package com.subgraph.orchid.hiddenservice;

public record HSDescriptorCookie(CookieType type, byte[] value) {
    public byte getAuthTypeByte() {
        return switch (type) {
            case COOKIE_BASIC -> 1;
            case COOKIE_STEALTH -> 2;
        };
    }

    public enum CookieType {COOKIE_BASIC, COOKIE_STEALTH}
}
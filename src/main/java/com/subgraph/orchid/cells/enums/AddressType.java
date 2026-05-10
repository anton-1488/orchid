package com.subgraph.orchid.cells.enums;

import org.jetbrains.annotations.NotNull;

public enum AddressType {
    /**
     * HOSTNAME Address Type.
     */
    HOSTNAME(0x00),

    /**
     * IPv4 Address Type.
     */
    IPv4(0x04),

    /**
     * IPv6 Address Type.
     */
    IPv6(0x06);

    private final int value;

    AddressType(int value) {
        this.value = value;
    }

    public static @NotNull AddressType fromValue(int value) {
        for (AddressType type : values()) {
            if (type.value == value) {
                return type;
            }
        }
        throw new IllegalArgumentException("Unknown address type: " + value);
    }

    public int getValue() {
        return value;
    }

    public byte getByteValue() {
        return (byte) value;
    }
}
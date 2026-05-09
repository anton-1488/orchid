package com.subgraph.orchid.hiddenservice;

import com.subgraph.orchid.crypto.TorPublicKey;
import com.subgraph.orchid.data.HexDigest;
import com.subgraph.orchid.data.IPv4Address;

public class IntroductionPoint {

    private HexDigest identity;
    private IPv4Address address;
    private int onionPort;
    private TorPublicKey onionKey;
    private TorPublicKey serviceKey;

    IntroductionPoint(HexDigest identity) {
        this.identity = identity;
    }

    void setOnionPort(int onionPort) {
        this.onionPort = onionPort;
    }

    boolean isValidDocument() {
        return identity != null && address != null && onionPort != 0 && onionKey != null && serviceKey != null;
    }

    public HexDigest getIdentity() {
        return identity;
    }

    public IPv4Address getAddress() {
        return address;
    }

    void setAddress(IPv4Address address) {
        this.address = address;
    }

    public int getPort() {
        return onionPort;
    }

    public TorPublicKey getOnionKey() {
        return onionKey;
    }

    void setOnionKey(TorPublicKey onionKey) {
        this.onionKey = onionKey;
    }

    public TorPublicKey getServiceKey() {
        return serviceKey;
    }

    void setServiceKey(TorPublicKey serviceKey) {
        this.serviceKey = serviceKey;
    }
}

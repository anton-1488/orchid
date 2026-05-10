package com.subgraph.orchid.hiddenservice;

import com.subgraph.orchid.crypto.TorPublicKey;
import com.subgraph.orchid.data.HexDigest;

import java.net.InetAddress;

public class IntroductionPoint {
    private final HexDigest identity;

    private InetAddress address;
    private int onionPort;
    private TorPublicKey onionKey;
    private TorPublicKey serviceKey;

    public IntroductionPoint(HexDigest identity) {
        this.identity = identity;
    }

    public void setOnionPort(int onionPort) {
        this.onionPort = onionPort;
    }

    public boolean isValidDocument() {
        return identity != null && address != null && onionPort != 0 && onionKey != null && serviceKey != null;
    }

    public HexDigest getIdentity() {
        return identity;
    }

    public InetAddress getAddress() {
        return address;
    }

    public void setAddress(InetAddress address) {
        this.address = address;
    }

    public int getPort() {
        return onionPort;
    }

    public TorPublicKey getOnionKey() {
        return onionKey;
    }

    public void setOnionKey(TorPublicKey onionKey) {
        this.onionKey = onionKey;
    }

    public TorPublicKey getServiceKey() {
        return serviceKey;
    }

    public void setServiceKey(TorPublicKey serviceKey) {
        this.serviceKey = serviceKey;
    }
}
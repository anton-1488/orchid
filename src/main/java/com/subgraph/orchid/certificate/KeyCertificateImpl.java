package com.subgraph.orchid.certificate;

import com.subgraph.orchid.Tor;
import com.subgraph.orchid.crypto.TorPublicKey;
import com.subgraph.orchid.data.HexDigest;

import java.net.InetAddress;
import java.nio.ByteBuffer;
import java.time.Instant;

public class KeyCertificateImpl implements KeyCertificate {
    private InetAddress directoryAddress;
    private int directoryPort;
    private HexDigest fingerprint;
    private TorPublicKey identityKey;
    private Instant keyPublished;
    private Instant keyExpires;
    private TorPublicKey signingKey;
    private String rawDocumentData;

    private boolean hasValidSignature = false;

    public void setValidSignature() {
        hasValidSignature = true;
    }

    @Override
    public boolean isValidDocument() {
        return hasValidSignature && (fingerprint != null) && (identityKey != null) && (keyPublished != null) && (keyExpires != null) && (signingKey != null);
    }

    @Override
    public InetAddress getDirectoryAddress() {
        return directoryAddress;
    }

    public void setDirectoryAddress(InetAddress address) {
        this.directoryAddress = address;
    }

    @Override
    public int getDirectoryPort() {
        return directoryPort;
    }

    public void setDirectoryPort(int port) {
        this.directoryPort = port;
    }

    @Override
    public HexDigest getAuthorityFingerprint() {
        return fingerprint;
    }

    public void setAuthorityFingerprint(HexDigest fingerprint) {
        this.fingerprint = fingerprint;
    }

    @Override
    public TorPublicKey getAuthorityIdentityKey() {
        return identityKey;
    }

    public void setAuthorityIdentityKey(TorPublicKey key) {
        this.identityKey = key;
    }

    @Override
    public TorPublicKey getAuthoritySigningKey() {
        return signingKey;
    }

    public void setAuthoritySigningKey(TorPublicKey key) {
        this.signingKey = key;
    }

    @Override
    public Instant getKeyPublishedTime() {
        return keyPublished;
    }

    public void setKeyPublishedTime(Instant time) {
        this.keyPublished = time;
    }

    @Override
    public Instant getKeyExpiryTime() {
        return keyExpires;
    }

    public void setKeyExpiryTime(Instant time) {
        this.keyExpires = time;
    }

    @Override
    public boolean isExpired() {
        return keyExpires != null && Instant.now().isAfter(keyExpires);
    }

    @Override
    public String getRawDocumentData() {
        return rawDocumentData;
    }

    public void setRawDocumentData(String rawData) {
        rawDocumentData = rawData;
    }

    @Override
    public ByteBuffer getRawDocumentBytes() {
        return getRawDocumentData() == null ? ByteBuffer.allocate(0) : ByteBuffer.wrap(getRawDocumentData().getBytes(Tor.getDefaultCharset()));
    }

    @Override
    public String toString() {
        return "KeyCertificateImpl{" +
                "directoryAddress=" + directoryAddress +
                ", directoryPort=" + directoryPort +
                ", fingerprint=" + fingerprint +
                ", identityKey=" + identityKey +
                ", keyPublished=" + keyPublished +
                ", keyExpires=" + keyExpires +
                ", signingKey=" + signingKey +
                ", rawDocumentData='" + rawDocumentData + '\'' +
                ", hasValidSignature=" + hasValidSignature +
                '}';
    }
}
package com.subgraph.orchid.consensus;

import com.subgraph.orchid.VoteAuthorityEntry;
import com.subgraph.orchid.data.HexDigest;

import java.net.InetAddress;
import java.util.ArrayList;
import java.util.List;

public class VoteAuthorityEntryImpl implements VoteAuthorityEntry {
    private final List<DirectorySignature> signatures = new ArrayList<>();
    private String nickname;
    private HexDigest identity;
    private String hostname;
    private InetAddress address;
    private int dirport = -1;
    private int orport = -1;
    private String contact;
    private HexDigest voteDigest;

    public String getNickname() {
        return nickname;
    }

    void setNickname(String nickname) {
        this.nickname = nickname;
    }

    public HexDigest getIdentity() {
        return identity;
    }

    void setIdentity(HexDigest identity) {
        this.identity = identity;
    }

    public String getHostname() {
        return hostname;
    }

    void setHostname(String hostname) {
        this.hostname = hostname;
    }

    public InetAddress getAddress() {
        return address;
    }

    void setAddress(InetAddress address) {
        this.address = address;
    }

    public int getDirectoryPort() {
        return dirport;
    }

    void setDirectoryPort(int port) {
        this.dirport = port;
    }

    public int getRouterPort() {
        return orport;
    }

    void setRouterPort(int port) {
        this.orport = port;
    }

    public String getContact() {
        return contact;
    }

    void setContact(String contact) {
        this.contact = contact;
    }

    public HexDigest getVoteDigest() {
        return voteDigest;
    }

    void setVoteDigest(HexDigest digest) {
        this.voteDigest = digest;
    }

    public List<DirectorySignature> getSignatures() {
        return signatures;
    }
}
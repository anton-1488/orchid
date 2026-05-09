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

    @Override
    public String getNickname() {
        return nickname;
    }

    public void setNickname(String nickname) {
        this.nickname = nickname;
    }

    @Override
    public HexDigest getIdentity() {
        return identity;
    }

    public void setIdentity(HexDigest identity) {
        this.identity = identity;
    }

    @Override
    public String getHostname() {
        return hostname;
    }

    public void setHostname(String hostname) {
        this.hostname = hostname;
    }

    @Override
    public InetAddress getAddress() {
        return address;
    }

    public void setAddress(InetAddress address) {
        this.address = address;
    }

    @Override
    public int getDirectoryPort() {
        return dirport;
    }

    public void setDirectoryPort(int port) {
        this.dirport = port;
    }

    @Override
    public int getRouterPort() {
        return orport;
    }

    public void setRouterPort(int port) {
        this.orport = port;
    }

    @Override
    public String getContact() {
        return contact;
    }

    public void setContact(String contact) {
        this.contact = contact;
    }

    @Override
    public HexDigest getVoteDigest() {
        return voteDigest;
    }

    public void setVoteDigest(HexDigest digest) {
        this.voteDigest = digest;
    }

    @Override
    public List<DirectorySignature> getSignatures() {
        return signatures;
    }
}
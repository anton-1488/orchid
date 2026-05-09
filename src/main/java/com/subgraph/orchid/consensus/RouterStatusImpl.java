package com.subgraph.orchid.consensus;

import com.subgraph.orchid.data.HexDigest;
import com.subgraph.orchid.data.exitpolicy.ExitPorts;
import com.subgraph.orchid.router.RouterStatus;

import java.net.InetAddress;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

public class RouterStatusImpl implements RouterStatus {
    private final Set<String> flags = new HashSet<>();
    private String nickname;
    private HexDigest identity;
    private HexDigest digest;
    private HexDigest microdescriptorDigest;
    private Instant publicationTime;
    private InetAddress address;
    private int routerPort;
    private int directoryPort;
    private String version;
    private int bandwidthEstimate;
    private int bandwidthMeasured;
    private boolean hasBandwidth;
    private ExitPorts exitPorts;

    public void setDigest(HexDigest digest) {
        this.digest = digest;
    }

    public void addFlag(String flag) {
        this.flags.add(flag);
    }

    public void setAcceptedPorts(String portList) {
        this.exitPorts = ExitPorts.createAcceptExitPorts(portList);
    }

    public void setRejectedPorts(String portList) {
        this.exitPorts = ExitPorts.createRejectExitPorts(portList);
    }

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
    public HexDigest getDescriptorDigest() {
        return digest;
    }

    @Override
    public HexDigest getMicrodescriptorDigest() {
        return microdescriptorDigest;
    }

    public void setMicrodescriptorDigest(HexDigest digest) {
        this.microdescriptorDigest = digest;
    }

    @Override
    public Instant getPublicationTime() {
        return publicationTime;
    }

    public void setPublicationTime(Instant timestamp) {
        this.publicationTime = timestamp;
    }

    @Override
    public InetAddress getAddress() {
        return address;
    }

    public void setAddress(InetAddress address) {
        this.address = address;
    }

    @Override
    public int getRouterPort() {
        return routerPort;
    }

    public void setRouterPort(int port) {
        this.routerPort = port;
    }

    @Override
    public boolean isDirectory() {
        return directoryPort != 0;
    }

    @Override
    public int getDirectoryPort() {
        return directoryPort;
    }

    public void setDirectoryPort(int port) {
        this.directoryPort = port;
    }

    @Override
    public boolean hasFlag(String flag) {
        return flags.contains(flag);
    }

    @Override
    public String getVersion() {
        return version;
    }

    public void setVersion(String version) {
        this.version = version;
    }

    @Override
    public boolean hasBandwidth() {
        return hasBandwidth;
    }

    @Override
    public int getEstimatedBandwidth() {
        return bandwidthEstimate;
    }

    public void setEstimatedBandwidth(int bandwidth) {
        this.bandwidthEstimate = bandwidth;
        hasBandwidth = true;
    }

    @Override
    public int getMeasuredBandwidth() {
        return bandwidthMeasured;
    }

    public void setMeasuredBandwidth(int bandwidth) {
        this.bandwidthMeasured = bandwidth;
    }

    @Override
    public ExitPorts getExitPorts() {
        return exitPorts;
    }

    @Override
    public String toString() {
        return String.format("Router: (%s)", String.join(" ", nickname, identity.toString(), digest.toString(), address.toString(), String.valueOf(routerPort), String.valueOf(directoryPort), version, exitPorts.toString()));
    }
}
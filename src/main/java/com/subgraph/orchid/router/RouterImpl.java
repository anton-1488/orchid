package com.subgraph.orchid.router;

import com.subgraph.orchid.crypto.TorPublicKey;
import com.subgraph.orchid.data.HexDigest;
import com.subgraph.orchid.directory.Directory;
import com.subgraph.orchid.document.Descriptor;
import com.subgraph.orchid.exceptions.TorException;
import com.subgraph.orchid.geoip.CountryCodeService;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.net.InetAddress;
import java.util.Collections;
import java.util.Objects;
import java.util.Set;

public class RouterImpl implements Router {
    private final Directory directory;
    private final HexDigest identityHash;
    protected volatile RouterStatus status;
    private volatile String cachedCountryCode;
    private volatile Descriptor descriptor;

    protected RouterImpl(Directory directory, @NotNull RouterStatus status) {
        this.directory = directory;
        this.identityHash = status.getIdentity();
        this.status = status;
        refreshDescriptor();
    }

    @Contract("_, _ -> new")
    public static @NotNull RouterImpl createFromRouterStatus(Directory directory, RouterStatus status) {
        return new RouterImpl(directory, status);
    }

    public void updateStatus(@NotNull RouterStatus status) {
        if (!identityHash.equals(status.getIdentity())) {
            throw new TorException("Identity hash does not match status update");
        }
        this.status = status;
        this.cachedCountryCode = null;
        this.descriptor = null;
        refreshDescriptor();
    }

    @Override
    public boolean isDescriptorDownloadable() {
        refreshDescriptor();
        if (descriptor != null) {
            return false;
        }

        long now = System.currentTimeMillis();
        long diff = now - status.getPublicationTime().toEpochMilli();
        return diff > (1000 * 60 * 10);
    }

    @Override
    public String getVersion() {
        return status.getVersion();
    }

    @Override
    public HexDigest getDescriptorDigest() {
        return status.getDescriptorDigest();
    }

    @Override
    public InetAddress getAddress() {
        return status.getAddress();
    }

    @Override
    public Descriptor getCurrentDescriptor() {
        refreshDescriptor();
        return descriptor;
    }

    private synchronized void refreshDescriptor() {
        if (descriptor != null || directory == null) {
            return;
        }
        if (status.getMicrodescriptorDigest() != null) {
            descriptor = directory.getMicrodescriptorFromCache(status.getMicrodescriptorDigest());
        } else if (status.getDescriptorDigest() != null) {
            descriptor = directory.getBasicDescriptorFromCache(status.getDescriptorDigest());
        }
    }

    @Override
    public HexDigest getMicrodescriptorDigest() {
        return status.getMicrodescriptorDigest();
    }

    public boolean hasFlag(String flag) {
        return status.hasFlag(flag);
    }

    @Override
    public boolean isHibernating() {
        RouterDescriptor rd = downcastDescriptor();
        return rd != null && rd.isHibernating();
    }

    @Override
    public boolean isRunning() {
        return hasFlag("Running");
    }

    @Override
    public boolean isValid() {
        return hasFlag("Valid");
    }

    @Override
    public boolean isBadExit() {
        return hasFlag("BadExit");
    }

    @Override
    public boolean isPossibleGuard() {
        return hasFlag("Guard");
    }

    @Override
    public boolean isExit() {
        return hasFlag("Exit");
    }

    @Override
    public boolean isFast() {
        return hasFlag("Fast");
    }

    @Override
    public boolean isStable() {
        return hasFlag("Stable");
    }

    @Override
    public boolean isHSDirectory() {
        return hasFlag("HSDir");
    }

    @Override
    public int getDirectoryPort() {
        return status.getDirectoryPort();
    }

    @Override
    public HexDigest getIdentityHash() {
        return identityHash;
    }

    @Override
    public TorPublicKey getIdentityKey() {
        RouterDescriptor rd = downcastDescriptor();
        return rd == null ? null : rd.getIdentityKey();
    }

    @Override
    public String getNickname() {
        return status.getNickname();
    }

    @Override
    public int getOnionPort() {
        return status.getRouterPort();
    }

    @Override
    public TorPublicKey getOnionKey() {
        refreshDescriptor();
        return descriptor == null ? null : descriptor.getOnionKey();
    }

    @Override
    public byte[] getNTorOnionKey() {
        refreshDescriptor();
        return descriptor == null ? null : descriptor.getNTorOnionKey();
    }

    @Override
    public boolean hasBandwidth() {
        return status.hasBandwidth();
    }

    @Override
    public int getEstimatedBandwidth() {
        return status.getEstimatedBandwidth();
    }

    @Override
    public int getMeasuredBandwidth() {
        return status.getMeasuredBandwidth();
    }

    @Override
    public Set<String> getFamilyMembers() {
        refreshDescriptor();
        return descriptor == null ? Collections.emptySet() : descriptor.getFamilyMembers();
    }

    @Override
    public int getAverageBandwidth() {
        RouterDescriptor rd = downcastDescriptor();
        return rd == null ? 0 : rd.getAverageBandwidth();
    }

    @Override
    public int getBurstBandwidth() {
        RouterDescriptor rd = downcastDescriptor();
        return rd == null ? 0 : rd.getBurstBandwidth();
    }

    @Override
    public int getObservedBandwidth() {
        RouterDescriptor rd = downcastDescriptor();
        return rd == null ? 0 : rd.getObservedBandwidth();
    }

    @Override
    public boolean exitPolicyAccepts(InetAddress address, int port) {
        refreshDescriptor();
        if (descriptor == null) {
            return false;
        } else if (address == null) {
            return descriptor.exitPolicyAccepts(port);
        } else {
            return descriptor.exitPolicyAccepts(address, port);
        }
    }

    @Override
    public boolean exitPolicyAccepts(int port) {
        return exitPolicyAccepts(null, port);
    }

    @Override
    public synchronized String getCountryCode() {
        cachedCountryCode = Objects.requireNonNullElse(cachedCountryCode, CountryCodeService.getInstance().getCountryCodeForAddress(getAddress()));
        return cachedCountryCode;
    }

    private @Nullable RouterDescriptor downcastDescriptor() {
        refreshDescriptor();
        if (descriptor instanceof RouterDescriptor descr) {
            return descr;
        } else {
            return null;
        }
    }

    @Override
    public String toString() {
        return "RouterImpl{" +
                "directory=" + directory +
                ", identityHash=" + identityHash +
                ", status=" + status +
                ", descriptor=" + descriptor +
                ", cachedCountryCode='" + cachedCountryCode + '\'' +
                '}';
    }
}
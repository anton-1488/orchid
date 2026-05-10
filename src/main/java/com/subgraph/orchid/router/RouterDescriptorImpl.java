package com.subgraph.orchid.router;

import com.subgraph.orchid.Tor;
import com.subgraph.orchid.crypto.TorPublicKey;
import com.subgraph.orchid.data.BandwidthHistory;
import com.subgraph.orchid.data.HexDigest;
import com.subgraph.orchid.data.exitpolicy.ExitPolicy;
import org.jetbrains.annotations.NotNull;

import java.net.InetAddress;
import java.nio.ByteBuffer;
import java.time.Instant;
import java.util.Collections;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class RouterDescriptorImpl implements RouterDescriptor {
    public static final Pattern VERSION_PATTERN = Pattern.compile("Tor (\\d+\\.\\d+\\.\\d+(?:\\.\\d+)?)");

    private final ExitPolicy exitPolicy = new ExitPolicy();

    private String nickname;
    private InetAddress address;
    private int routerPort;
    private int directoryPort;
    private int averageBandwidth = -1;
    private int burstBandwidth = -1;
    private int observedBandwidth = -1;
    private String platform;
    private Instant published;
    private HexDigest fingerprint;
    private boolean hibernating;
    private int uptime;
    private TorPublicKey onionKey;
    private byte[] ntorOnionKey;
    private TorPublicKey identityKey;
    private String contact;
    private Set<String> familyMembers = Collections.emptySet();
    private Set<Integer> linkProtocols = Collections.emptySet();
    private Set<Integer> circuitProtocols = Collections.emptySet();
    private BandwidthHistory readHistory;
    private BandwidthHistory writeHistory;
    private boolean eventDNS = false;
    private boolean cachesExtraInfo = false;
    private boolean hiddenServiceDir = false;
    private HexDigest extraInfoDigest = null;
    private boolean allowSingleHopExits = false;
    private boolean hasValidSignature = false;
    private HexDigest descriptorDigest;
    private String rawDocumentData;
    private long lastListed;
    private CacheLocation cacheLocation = CacheLocation.NOT_CACHED;

    public void setPublished(Instant published) {
        this.published = published;
    }

    public void setNtorOnionKey(byte[] key) {
        this.ntorOnionKey = key;
    }

    public void setEventDNS() {
        eventDNS = true;
    }

    public void setHiddenServiceDir() {
        hiddenServiceDir = true;
    }

    public void setCachesExtraInfo() {
        cachesExtraInfo = true;
    }

    public void setAllowSingleHopExits() {
        allowSingleHopExits = true;
    }

    public void setValidSignature() {
        hasValidSignature = true;
    }

    public void setDescriptorHash(HexDigest digest) {
        descriptorDigest = digest;
    }

    public void addAcceptRule(String rule) {
        exitPolicy.addAcceptRule(rule);
    }

    public void addRejectRule(String rule) {
        exitPolicy.addRejectRule(rule);
    }

    public void setBandwidthValues(int average, int burst, int observed) {
        this.averageBandwidth = average;
        this.burstBandwidth = burst;
        this.observedBandwidth = observed;
    }

    public void addFamilyMember(String familyMember) {
        if (familyMembers.isEmpty()) {
            familyMembers = new HashSet<>();
        }
        familyMembers.add(familyMember);
    }

    public void addCircuitProtocolVersion(int version) {
        if (circuitProtocols.isEmpty()) {
            circuitProtocols = new HashSet<>();
        }
        circuitProtocols.add(version);
    }

    public void addLinkProtocolVersion(int version) {
        if (linkProtocols.isEmpty()) {
            linkProtocols = new HashSet<>();
        }
        linkProtocols.add(version);
    }

    @Override
    public boolean isValidDocument() {
        // verify required fields exist, see dirspec.txt section 2.1
        return hasValidSignature && (nickname != null) && (address != null) && (averageBandwidth != -1) && (routerPort != 0 || directoryPort != 0) && (published != null) && (onionKey != null) && (identityKey != null) && (descriptorDigest != null);
    }

    @Override
    public String getNickname() {
        return nickname;
    }

    public void setNickname(String nickname) {
        this.nickname = nickname;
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
    public int getDirectoryPort() {
        return directoryPort;
    }

    public void setDirectoryPort(int port) {
        this.directoryPort = port;
    }

    @Override
    public int getAverageBandwidth() {
        return averageBandwidth;
    }

    @Override
    public int getBurstBandwidth() {
        return burstBandwidth;
    }

    @Override
    public int getObservedBandwidth() {
        return observedBandwidth;
    }

    @Override
    public String getPlatform() {
        return platform;
    }

    public void setPlatform(String platform) {
        this.platform = platform;
    }

    @Override
    public HexDigest getFingerprint() {
        return fingerprint;
    }

    public void setFingerprint(HexDigest fingerprint) {
        this.fingerprint = fingerprint;
    }

    @Override
    public int getUptime() {
        return uptime;
    }

    public void setUptime(int uptime) {
        this.uptime = uptime;
    }

    @Override
    public TorPublicKey getOnionKey() {
        return onionKey;
    }

    public void setOnionKey(TorPublicKey key) {
        this.onionKey = key;
    }

    @Override
    public byte[] getNTorOnionKey() {
        return ntorOnionKey;
    }

    @Override
    public TorPublicKey getIdentityKey() {
        return identityKey;
    }

    public void setIdentityKey(TorPublicKey key) {
        this.identityKey = key;
    }

    @Override
    public String getContact() {
        return contact;
    }

    public void setContact(String contact) {
        this.contact = contact;
    }

    @Override
    public boolean isHibernating() {
        return hibernating;
    }

    public void setHibernating(boolean flag) {
        this.hibernating = flag;
    }

    @Override
    public boolean cachesExtraInfo() {
        return cachesExtraInfo;
    }

    @Override
    public boolean allowsSingleHopExits() {
        return allowSingleHopExits;
    }

    @Override
    public Instant getPublishedTime() {
        return published;
    }

    @Override
    public boolean exitPolicyAccepts(InetAddress address, int port) {
        return exitPolicy.acceptsDestination(address, port);
    }

    @Override
    public boolean exitPolicyAccepts(int port) {
        return exitPolicy.acceptsPort(port);
    }

    @Override
    public HexDigest getExtraInfoDigest() {
        return extraInfoDigest;
    }

    public void setExtraInfoDigest(HexDigest digest) {
        this.extraInfoDigest = digest;
    }

    @Override
    public boolean isHiddenServiceDirectory() {
        return hiddenServiceDir;
    }

    @Override
    public Set<String> getFamilyMembers() {
        return familyMembers;
    }

    @Override
    public boolean supportsEventDNS() {
        return eventDNS;
    }

    public BandwidthHistory getReadHistory() {
        return readHistory;
    }

    public void setReadHistory(BandwidthHistory history) {
        this.readHistory = history;
    }

    public BandwidthHistory getWriteHistory() {
        return writeHistory;
    }

    public void setWriteHistory(BandwidthHistory history) {
        this.writeHistory = history;
    }

    @Override
    public boolean isNewerThan(@NotNull RouterDescriptor other) {
        return other.getPublishedTime().isBefore(published);
    }

    @Override
    public HexDigest getDescriptorDigest() {
        return descriptorDigest;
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
    public ExitPolicy getExitPolicy() {
        return exitPolicy;
    }

    @Override
    public long getLastListed() {
        return lastListed;
    }

    @Override
    public void setLastListed(long timestamp) {
        this.lastListed = timestamp;
    }

    @Override
    public CacheLocation getCacheLocation() {
        return cacheLocation;
    }

    @Override
    public void setCacheLocation(CacheLocation location) {
        this.cacheLocation = location;
    }

    @Override
    public int getBodyLength() {
        return rawDocumentData.length();
    }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        RouterDescriptorImpl that = (RouterDescriptorImpl) o;
        return Objects.equals(descriptorDigest, that.descriptorDigest);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(descriptorDigest);
    }

    @Override
    public String getVersion() {
        if (platform == null) {
            return "";
        }

        Matcher matcher = VERSION_PATTERN.matcher(platform);
        return matcher.find() ? matcher.group(1) : "";
    }

    @Override
    public String toString() {
        return "RouterDescriptorImpl{" +
                "exitPolicy=" + exitPolicy +
                ", nickname='" + nickname + '\'' +
                ", platform='" + platform + '\'' +
                ", uptime=" + uptime +
                ", identityKey=" + identityKey +
                ", contact='" + contact + '\'' +
                ", familyMembers=" + familyMembers +
                ", eventDNS=" + eventDNS +
                ", allowSingleHopExits=" + allowSingleHopExits +
                ", descriptorDigest=" + descriptorDigest +
                ", lastListed=" + lastListed +
                '}';
    }
}
package com.subgraph.orchid.hiddenservice;

import com.subgraph.orchid.crypto.TorPublicKey;
import com.subgraph.orchid.crypto.TorRandom;
import com.subgraph.orchid.data.HexDigest;
import com.subgraph.orchid.data.Timestamp;

import java.net.InetAddress;
import java.util.ArrayList;
import java.util.List;

public class HSDescriptor {
    private final static long MS_24_HOURS = (24 * 60 * 60 * 1000);
    private final HiddenService hiddenService;
    private HexDigest descriptorId;
    private Timestamp publicationTime;
    private HexDigest secretIdPart;
    private TorPublicKey permanentKey;
    private int[] protocolVersions;
    private List<IntroductionPoint> introductionPoints;

    public HSDescriptor(HiddenService hiddenService) {
        this.hiddenService = hiddenService;
        introductionPoints = new ArrayList<IntroductionPoint>();
    }

    HiddenService getHiddenService() {
        return hiddenService;
    }

    void addIntroductionPoint(IntroductionPoint ip) {
        introductionPoints.add(ip);
    }

    HexDigest getDescriptorId() {
        return descriptorId;
    }

    void setDescriptorId(HexDigest descriptorId) {
        this.descriptorId = descriptorId;
    }

    int getVersion() {
        return 2;
    }

    TorPublicKey getPermanentKey() {
        return permanentKey;
    }

    void setPermanentKey(TorPublicKey permanentKey) {
        this.permanentKey = permanentKey;
    }

    HexDigest getSecretIdPart() {
        return secretIdPart;
    }

    void setSecretIdPart(HexDigest secretIdPart) {
        this.secretIdPart = secretIdPart;
    }

    InetAddress getPublicationTime() {
        return publicationTime;
    }

    void setPublicationTime(Timestamp ts) {
        this.publicationTime = ts;
    }

    int[] getProtocolVersions() {
        return protocolVersions;
    }

    void setProtocolVersions(int[] protocolVersions) {
        this.protocolVersions = protocolVersions;
    }

    boolean isExpired() {
        final long now = System.currentTimeMillis();
        final long then = publicationTime.getTime();
        return (now - then) > MS_24_HOURS;
    }

    List<IntroductionPoint> getIntroductionPoints() {
        return new ArrayList<IntroductionPoint>(introductionPoints);
    }

    List<IntroductionPoint> getShuffledIntroductionPoints() {
        return shuffle(getIntroductionPoints());
    }

    private List<IntroductionPoint> shuffle(List<IntroductionPoint> list) {
        final TorRandom r = new TorRandom();
        final int sz = list.size();
        for (int i = 0; i < sz; i++) {
            swap(list, i, r.nextInt(sz));
        }
        return list;
    }

    private void swap(List<IntroductionPoint> list, int a, int b) {
        if (a == b) {
            return;
        }
        final IntroductionPoint tmp = list.get(a);
        list.set(a, list.get(b));
        list.set(b, tmp);
    }
}

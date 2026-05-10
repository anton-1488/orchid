package com.subgraph.orchid.hiddenservice;

import com.subgraph.orchid.crypto.TorPublicKey;
import com.subgraph.orchid.crypto.TorRandom;
import com.subgraph.orchid.data.HexDigest;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public class HSDescriptor {
    private final static long MS_24_HOURS = (24 * 60 * 60 * 1000);
    private final HiddenService hiddenService;
    private HexDigest descriptorId;
    private Instant publicationTime;
    private HexDigest secretIdPart;
    private TorPublicKey permanentKey;
    private int[] protocolVersions;
    private final List<IntroductionPoint> introductionPoints;

    public HSDescriptor(HiddenService hiddenService) {
        this.hiddenService = hiddenService;
        introductionPoints = new ArrayList<>();
    }

    public HiddenService getHiddenService() {
        return hiddenService;
    }

    public void addIntroductionPoint(IntroductionPoint ip) {
        introductionPoints.add(ip);
    }

    public HexDigest getDescriptorId() {
        return descriptorId;
    }

    public void setDescriptorId(HexDigest descriptorId) {
        this.descriptorId = descriptorId;
    }

    public int getVersion() {
        return 2;
    }

    public TorPublicKey getPermanentKey() {
        return permanentKey;
    }

    public void setPermanentKey(TorPublicKey permanentKey) {
        this.permanentKey = permanentKey;
    }

    public HexDigest getSecretIdPart() {
        return secretIdPart;
    }

    public void setSecretIdPart(HexDigest secretIdPart) {
        this.secretIdPart = secretIdPart;
    }

    public Instant getPublicationTime() {
        return publicationTime;
    }

    public void setPublicationTime(Instant ts) {
        this.publicationTime = ts;
    }

    public int[] getProtocolVersions() {
        return protocolVersions;
    }

    public void setProtocolVersions(int[] protocolVersions) {
        this.protocolVersions = protocolVersions;
    }

    public boolean isExpired() {
        long now = System.currentTimeMillis();
        long then = publicationTime.toEpochMilli();
        return (now - then) > MS_24_HOURS;
    }

    public List<IntroductionPoint> getIntroductionPoints() {
        return new ArrayList<>(introductionPoints);
    }

    public List<IntroductionPoint> getShuffledIntroductionPoints() {
        return shuffle(getIntroductionPoints());
    }

    @Contract("_ -> param1")
    private @NotNull List<IntroductionPoint> shuffle(@NotNull List<IntroductionPoint> list) {
        int sz = list.size();
        for (int i = 0; i < sz; i++) {
            swap(list, i, TorRandom.nextInt(sz));
        }
        return list;
    }

    private void swap(List<IntroductionPoint> list, int a, int b) {
        if (a == b) {
            return;
        }
        IntroductionPoint tmp = list.get(a);
        list.set(a, list.get(b));
        list.set(b, tmp);
    }
}
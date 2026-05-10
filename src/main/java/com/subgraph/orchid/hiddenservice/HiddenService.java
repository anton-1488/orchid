package com.subgraph.orchid.hiddenservice;

import com.subgraph.orchid.circuits.HiddenServiceCircuit;
import com.subgraph.orchid.config.TorConfig;
import com.subgraph.orchid.crypto.TorMessageDigest;
import com.subgraph.orchid.data.HexDigest;
import com.subgraph.orchid.hiddenservice.HSDescriptorCookie.CookieType;
import org.bouncycastle.util.encoders.Base32;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

public class HiddenService {
    private final TorConfig config;
    private final byte[] permanentId;

    private HSDescriptor descriptor;
    private HiddenServiceCircuit circuit;

    public HiddenService(TorConfig config, byte[] permanentId) {
        this.config = config;
        this.permanentId = permanentId;
    }

    public static byte[] decodeOnion(@NotNull String onionAddress) {
        int idx = onionAddress.indexOf(".onion");
        if (idx == -1) {
            return Base32.decode(onionAddress);
        } else {
            return Base32.decode(onionAddress.substring(0, idx));
        }
    }

    @Contract(pure = true)
    public static byte @NotNull [] calculateTimePeriod(long currentTime, int idByte) {
        long t = (currentTime + (idByte * 86400L / 256)) / 86400L;
        return toNetworkBytes(t);
    }

    @Contract(pure = true)
    public static byte @NotNull [] toNetworkBytes(long value) {
        byte[] result = new byte[4];
        for (int i = 3; i >= 0; i--) {
            result[i] = (byte) (value & 0xFF);
            value >>= 8;
        }
        return result;
    }

    public String getOnionAddress() {
        return Base32.toBase32String(permanentId) + ".onion";
    }

    public boolean hasCurrentDescriptor() {
        return (descriptor != null && !descriptor.isExpired());
    }

    public HSDescriptor getDescriptor() {
        return descriptor;
    }

    public void setDescriptor(HSDescriptor descriptor) {
        this.descriptor = descriptor;
    }

    public HiddenServiceCircuit getCircuit() {
        return circuit;
    }

    public void setCircuit(HiddenServiceCircuit circuit) {
        this.circuit = circuit;
    }

    public HSDescriptorCookie getAuthenticationCookie() {
        //TODO: review hid serv auth
        return config.getHidServAuth(getOnionAddress());
    }

    public List<HexDigest> getAllCurrentDescriptorIds() {
        List<HexDigest> ids = new ArrayList<>();
        ids.add(getCurrentDescriptorId(0));
        ids.add(getCurrentDescriptorId(1));
        return ids;
    }

    public HexDigest getCurrentDescriptorId(int replica) {
        TorMessageDigest digest = new TorMessageDigest();
        digest.update(permanentId);
        digest.update(getCurrentSecretId(replica));
        return digest.getHexDigest();
    }

    public byte[] getCurrentSecretId(int replica) {
        TorMessageDigest digest = new TorMessageDigest();
        digest.update(getCurrentTimePeriod());
        HSDescriptorCookie cookie = getAuthenticationCookie();
        if (cookie != null && cookie.type() == CookieType.COOKIE_STEALTH) {
            digest.update(cookie.value());
        }
        digest.update(new byte[]{(byte) replica});
        return digest.getDigestBytes();
    }

    public byte[] getCurrentTimePeriod() {
        long now = System.currentTimeMillis() / 1000;
        int idByte = permanentId[0] & 0xFF;
        return calculateTimePeriod(now, idByte);
    }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        HiddenService that = (HiddenService) o;
        return Objects.deepEquals(permanentId, that.permanentId);
    }

    @Override
    public int hashCode() {
        return Arrays.hashCode(permanentId);
    }
}
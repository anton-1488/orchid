package com.subgraph.orchid.hiddenservice;

import com.subgraph.orchid.crypto.TorMessageDigest;
import com.subgraph.orchid.crypto.TorStreamCipher;
import com.subgraph.orchid.exceptions.HSAuthenticationException;
import com.subgraph.orchid.exceptions.TorParsingException;
import com.subgraph.orchid.hiddenservice.HSDescriptorCookie.CookieType;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class HSAuthentication {
    private final static int BASIC_ID_LENGTH = 4;
    private final HSDescriptorCookie cookie;

    public HSAuthentication(HSDescriptorCookie cookie) {
        this.cookie = cookie;
    }

    public byte[] decryptIntroductionPoints(byte[] content) throws HSAuthenticationException {
        ByteBuffer buffer = ByteBuffer.wrap(content);
        int firstByte = buffer.get() & 0xFF;
        if (firstByte == 1) {
            return decryptIntroductionPointsWithBasicAuth(buffer);
        } else if (firstByte == 2) {
            return decryptIntroductionPointsWithStealthAuth(buffer);
        } else {
            throw new HSAuthenticationException("Introduction points section begins with unrecognized byte (" + firstByte + ")");
        }
    }

    @Contract("_ -> new")
    private @NotNull BasicAuthEntry createEntry(@NotNull ByteBuffer bb) {
        byte[] id = new byte[BASIC_ID_LENGTH];
        byte[] skey = new byte[TorStreamCipher.KEY_LEN];
        bb.get(id);
        bb.get(skey);
        return new BasicAuthEntry(id, skey);
    }

    private byte @NotNull [] decryptIntroductionPointsWithBasicAuth(ByteBuffer buffer) throws HSAuthenticationException {
        if (cookie == null || cookie.type() != CookieType.COOKIE_BASIC) {
            throw new TorParsingException("Introduction points encrypted with 'basic' authentication and no cookie available to decrypt");
        }

        List<BasicAuthEntry> entries = readBasicEntries(buffer);
        byte[] iv = readAuthIV(buffer);
        byte[] id = generateAuthId(iv);
        byte[] k = findKeyInAuthEntries(entries, id);

        return decryptRemaining(buffer, k, iv);
    }

    private @NotNull List<BasicAuthEntry> readBasicEntries(@NotNull ByteBuffer b) {
        int blockCount = b.get() & 0xFF;
        int entryCount = blockCount * 16;
        List<BasicAuthEntry> entries = new ArrayList<>(entryCount);
        for (int i = 0; i < entryCount; i++) {
            entries.add(createEntry(b));
        }
        return entries;
    }

    private byte @NotNull [] readAuthIV(@NotNull ByteBuffer b) {
        byte[] iv = new byte[16];
        b.get(iv);
        return iv;
    }

    private byte @NotNull [] generateAuthId(byte[] iv) {
        TorMessageDigest md = new TorMessageDigest();
        md.update(cookie.value());
        md.update(iv);
        byte[] digest = md.getDigestBytes();
        byte[] id = new byte[BASIC_ID_LENGTH];
        System.arraycopy(digest, 0, id, 0, BASIC_ID_LENGTH);
        return id;
    }

    private byte[] findKeyInAuthEntries(@NotNull List<BasicAuthEntry> entries, byte[] id) throws HSAuthenticationException {
        for (BasicAuthEntry e : entries) {
            if (Arrays.equals(id, e.id)) {
                return decryptAuthEntry(e);
            }
        }
        throw new HSAuthenticationException("Could not find matching cookie id for basic authentication");
    }

    private byte[] decryptAuthEntry(@NotNull BasicAuthEntry entry) throws HSAuthenticationException {
        TorStreamCipher cipher = TorStreamCipher.createFromKeyBytes(cookie.value());
        cipher.encrypt(entry.skey);
        return entry.skey;
    }

    private byte @NotNull [] decryptRemaining(@NotNull ByteBuffer buffer, byte[] key, byte[] iv) {
        TorStreamCipher streamCipher = TorStreamCipher.createFromKeyBytesWithIV(key, iv);
        byte[] remaining = new byte[buffer.remaining()];
        buffer.get(remaining);
        streamCipher.encrypt(remaining);
        return remaining;
    }

    private byte @NotNull [] decryptIntroductionPointsWithStealthAuth(ByteBuffer buffer) {
        if (cookie == null || cookie.type() != CookieType.COOKIE_STEALTH) {
            throw new TorParsingException("Introduction points encrypted with 'stealth' authentication and no cookie available to descrypt");
        }
        byte[] iv = readAuthIV(buffer);
        return decryptRemaining(buffer, cookie.value(), iv);
    }

    private record BasicAuthEntry(byte[] id, byte[] skey) {
    }
}
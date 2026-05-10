package com.subgraph.orchid.hiddenservice;

import com.subgraph.orchid.cells.Cell;
import com.subgraph.orchid.cells.RelayCell;
import com.subgraph.orchid.cells.enums.RelayCellCommand;
import com.subgraph.orchid.cells.io.CellReader;
import com.subgraph.orchid.cells.io.CellWriter;
import com.subgraph.orchid.circuits.Circuit;
import com.subgraph.orchid.crypto.TorPublicKey;
import com.subgraph.orchid.router.Router;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.ByteBuffer;

public class IntroductionProcessor {
    private final static int INTRODUCTION_PROTOCOL_VERSION = 3;
    private static final Logger log = LoggerFactory.getLogger(IntroductionProcessor.class);

    private final HiddenService hiddenService;
    private final Circuit introductionCircuit;
    private final IntroductionPoint introductionPoint;

    protected IntroductionProcessor(HiddenService hiddenService, Circuit introductionCircuit, IntroductionPoint introductionPoint) {
        this.hiddenService = hiddenService;
        this.introductionCircuit = introductionCircuit;
        this.introductionPoint = introductionPoint;
    }

    public TorPublicKey getServiceKey() {
        return introductionPoint.getServiceKey();
    }

    public boolean sendIntroduce(TorPublicKey permanentKey, byte[] publicKeyBytes, byte[] rendezvousCookie, Router rendezvousRouter) {
        RelayCell introduceCell = introductionCircuit.createRelayCell(RelayCellCommand.INTRODUCE1, 0, introductionCircuit.getFinalCircuitNode());
        CellWriter writer = introduceCell.getCellWriter();

        byte[] payload = createIntroductionPayload(rendezvousRouter, publicKeyBytes, rendezvousCookie, permanentKey);
        TorPublicKey serviceKey = introductionPoint.getServiceKey();
        writer.putByteArray(serviceKey.getFingerprint().getRawBytes());
        writer.putByteArray(payload);
        introductionCircuit.sendRelayCell(introduceCell);

        RelayCell response = introductionCircuit.receiveRelayCell();
        if (response == null) {
            log.debug("Timeout waiting for response to INTRODUCE1 cell");
            return false;
        }
        CellReader reader = response.getCellReader();

        if (reader.remaining() == 0) {
            return true;
        } else {
            log.warn("INTRODUCE_ACK indicates that introduction was not forwarded: {}", reader.getByte());
            return false;
        }
    }

    public void markCircuitForClose() {
        introductionCircuit.markForClose();
    }

    private byte[] createIntroductionPayload(Router rendezvousRouter, byte[] publicKeyBytes, byte[] rendezvousCookie, TorPublicKey encryptionKey) {
        ByteBuffer buffer = createIntroductionBuffer((int) (System.currentTimeMillis() / 1000), rendezvousRouter, rendezvousCookie, publicKeyBytes);
        return encryptIntroductionBuffer(buffer, encryptionKey);
    }

    private @NotNull ByteBuffer createIntroductionBuffer(int timestamp, @NotNull Router rr, byte[] cookie, byte[] dhPublic) {
        ByteBuffer buffer = ByteBuffer.allocate(Cell.DEFAULT_CELL_LEN);
        byte[] rpAddress = rr.getAddress().getAddress();
        short rpPort = (short) rr.getOnionPort();
        byte[] rpIdentity = rr.getIdentityHash().getRawBytes();
        byte[] rpOnionKey = rr.getOnionKey().getRawBytes();

        buffer.put((byte) INTRODUCTION_PROTOCOL_VERSION);    // VER    Version byte: set to 3.          [1 octet]
        addAuthentication(buffer);
        buffer.put((byte) 0);                                // AUTHT  The auth type that is used       [1 octet]
        buffer.putInt(timestamp);                            // TS     A timestamp                      [4 octets]
        buffer.put(rpAddress);                               // IP     Rendezvous point's address       [4 octets]
        buffer.putShort(rpPort);                             // PORT   Rendezvous point's OR port       [2 octets]
        buffer.put(rpIdentity);                              // ID     Rendezvous point identity ID     [20 octets]
        buffer.putShort((short) rpOnionKey.length);          // KLEN   Length of onion key              [2 octets]
        buffer.put(rpOnionKey);                              // KEY    Rendezvous point onion key       [KLEN octets]
        buffer.put(cookie);                                  // RC     Rendezvous cookie                [20 octets]
        buffer.put(dhPublic);                                // g^x    Diffie-Hellman data, part 1      [128 octets]

        return buffer;
    }

    private void addAuthentication(ByteBuffer buffer) {
        HSDescriptorCookie cookie = hiddenService.getAuthenticationCookie();
        if (cookie == null) {
            buffer.put((byte) 0);
        } else {
            buffer.put(cookie.getAuthTypeByte());
            buffer.putShort((short) cookie.value().length);
            buffer.put(cookie.value());
        }
    }

    @Contract("_, _ -> new")
    private byte @NotNull [] encryptIntroductionBuffer(@NotNull ByteBuffer buffer, TorPublicKey key) {
        //TODO: Implement HS-NTor handshake protocol
        return new byte[0];
    }
}
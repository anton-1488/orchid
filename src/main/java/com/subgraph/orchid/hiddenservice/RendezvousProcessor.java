package com.subgraph.orchid.hiddenservice;

import com.subgraph.orchid.cells.RelayCell;
import com.subgraph.orchid.cells.enums.RelayCellCommand;
import com.subgraph.orchid.cells.io.CellReader;
import com.subgraph.orchid.cells.io.CellWriter;
import com.subgraph.orchid.circuits.CircuitNodeCryptoState;
import com.subgraph.orchid.circuits.CircuitNodeImpl;
import com.subgraph.orchid.circuits.HiddenServiceCircuit;
import com.subgraph.orchid.circuits.InternalCircuit;
import com.subgraph.orchid.crypto.TorMessageDigest;
import com.subgraph.orchid.crypto.TorNTorKeyAgreement;
import com.subgraph.orchid.crypto.TorRandom;
import com.subgraph.orchid.data.HexDigest;
import com.subgraph.orchid.router.Router;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigInteger;

public class RendezvousProcessor {
    private final static int RENDEZVOUS_COOKIE_LEN = 20;
    private static final Logger log = LoggerFactory.getLogger(RendezvousProcessor.class);

    private final InternalCircuit circuit;
    private final byte[] cookie;

    protected RendezvousProcessor(InternalCircuit circuit) {
        this.circuit = circuit;
        this.cookie = TorRandom.getBytes(RENDEZVOUS_COOKIE_LEN);
    }

    public boolean establishRendezvous() {
        RelayCell cell = circuit.createRelayCell(RelayCellCommand.ESTABLISH_RENDEZVOUS, 0, circuit.getFinalCircuitNode());
        CellWriter writer = cell.getCellWriter();
        writer.putByteArray(cookie);
        circuit.sendRelayCell(cell);

        RelayCell response = circuit.receiveRelayCell();
        if (response == null) {
            log.info("Timeout waiting for Rendezvous establish response");
            return false;
        } else if (response.getRelayCommand() != RelayCellCommand.RENDEZVOUS_ESTABLISHED) {
            log.info("Response received from Rendezvous establish was not expected acknowledgement, Relay Command: {}", response.getRelayCommand());
            return false;
        } else {
            return true;
        }
    }

    public HiddenServiceCircuit processRendezvous2(TorNTorKeyAgreement agreement) {
        RelayCell cell = circuit.receiveRelayCell();
        if (cell == null) {
            log.info("Timeout waiting for RENDEZVOUS2");
            return null;
        } else if (cell.getRelayCommand() != RelayCellCommand.RENDEZVOUS2) {
            log.warn("Unexpected Relay cell type received while waiting for RENDEZVOUS2: {}", cell.getRelayCommand());
            return null;
        }

        BigInteger peerPublic = readPeerPublic(cell.getCellReader());
        HexDigest handshakeDigest = readHandshakeDigest(cell.getCellReader());
        if (handshakeDigest == null) {
            return null;
        }

        byte[] verifyHash = new byte[TorMessageDigest.TOR_DIGEST_SIZE];
        byte[] keyMaterial = new byte[CircuitNodeCryptoState.KEY_MATERIAL_SIZE];
        if (!agreement.deriveKeysFromHandshakeResponse(handshakeDigest.getRawBytes(), keyMaterial, verifyHash)) {
            log.warn("Error deriving session keys while extending to hidden service");
            return null;
        }

        return circuit.connectHiddenService(CircuitNodeImpl.createAnonymous(circuit.getFinalCircuitNode(), keyMaterial, verifyHash));
    }

    private @NotNull BigInteger readPeerPublic(@NotNull CellReader cell) {
        byte[] dhPublic = new byte[TorNTorKeyAgreement.CURVE25519_PUBKEY_LEN];
        cell.getByteArray(dhPublic);
        return new BigInteger(1, dhPublic);
    }

    public HexDigest readHandshakeDigest(@NotNull CellReader cell) {
        byte[] digestBytes = new byte[TorMessageDigest.TOR_DIGEST_SIZE];
        cell.getByteArray(digestBytes);
        return HexDigest.createFromDigestBytes(digestBytes);
    }

    public byte[] getCookie() {
        return cookie;
    }

    public Router getRendezvousRouter() {
        return circuit.getFinalCircuitNode().getRouter();
    }
}
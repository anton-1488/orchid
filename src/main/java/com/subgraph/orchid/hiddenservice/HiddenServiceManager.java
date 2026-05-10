package com.subgraph.orchid.hiddenservice;

import com.subgraph.orchid.Stream;
import com.subgraph.orchid.circuits.CircuitManagerImpl;
import com.subgraph.orchid.circuits.HiddenServiceCircuit;
import com.subgraph.orchid.config.TorConfig;
import com.subgraph.orchid.directory.Directory;
import com.subgraph.orchid.exceptions.OpenFailedException;
import com.subgraph.orchid.exceptions.StreamConnectFailedException;
import com.subgraph.orchid.exceptions.TorException;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeoutException;

public class HiddenServiceManager {
    private final static int RENDEZVOUS_RETRY_COUNT = 5;
    private final static int HS_STREAM_TIMEOUT = 20000;
    private static final Logger log = LoggerFactory.getLogger(HiddenServiceManager.class);

    private final Map<String, HiddenService> hiddenServices = new ConcurrentHashMap<>();
    private final TorConfig config;
    private final Directory directory;
    private final HSDirectories hsDirectories;
    private final CircuitManagerImpl circuitManager;

    public HiddenServiceManager(TorConfig config, Directory directory, CircuitManagerImpl circuitManager) {
        this.config = config;
        this.directory = directory;
        this.hsDirectories = new HSDirectories(directory);
        this.circuitManager = circuitManager;
    }

    public Stream getStreamTo(String onion, int port) throws OpenFailedException, InterruptedException, TimeoutException {
        HiddenService hs = getHiddenServiceForOnion(onion);
        HiddenServiceCircuit circuit = getCircuitTo(hs);

        try {
            return circuit.openStream(port, HS_STREAM_TIMEOUT);
        } catch (StreamConnectFailedException e) {
            throw new OpenFailedException("Failed to open stream to hidden service. " + "Reason " + e.getReason());
        }
    }

    private synchronized HiddenServiceCircuit getCircuitTo(@NotNull HiddenService hs) throws OpenFailedException {
        if (hs.getCircuit() == null) {
            final HiddenServiceCircuit c = openCircuitTo(hs);
            hs.setCircuit(c);
        }
        return hs.getCircuit();
    }

    private @NotNull HiddenServiceCircuit openCircuitTo(HiddenService hs) throws OpenFailedException {
        HSDescriptor descriptor = getDescriptorFor(hs);
        for (int i = 0; i < RENDEZVOUS_RETRY_COUNT; i++) {
            final HiddenServiceCircuit c = openRendezvousCircuit(hs, descriptor);
            if (c != null) {
                return c;
            }
        }
        throw new OpenFailedException("Failed to open circuit to hidden service.");
    }

    public HSDescriptor getDescriptorFor(@NotNull HiddenService hs) throws OpenFailedException {
        if (hs.hasCurrentDescriptor()) {
            return hs.getDescriptor();
        }

        HSDescriptor descriptor = downloadDescriptorFor(hs);
        if (descriptor == null) {
            String msg = "Failed to download HS descriptor for hidden service.";
            log.error(msg);
            throw new OpenFailedException(msg);
        }
        hs.setDescriptor(descriptor);
        return descriptor;
    }

    private HSDescriptor downloadDescriptorFor(@NotNull HiddenService hs) {
        log.debug("Downloading HS descriptor for hidden service.");
        List<HSDescriptorDirectory> dirs = hsDirectories.getDirectoriesForHiddenService(hs);
        HSDescriptorDownloader downloader = new HSDescriptorDownloader(hs, circuitManager, dirs);
        return downloader.downloadDescriptor();
    }

    public HiddenService getHiddenServiceForOnion(@NotNull String onion) throws OpenFailedException {
        String key = onion.endsWith(".onion") ? onion.substring(0, onion.length() - 6) : onion;
        return hiddenServices.putIfAbsent(key, createHiddenServiceFor(key));
    }

    @Contract("_ -> new")
    private @NotNull HiddenService createHiddenServiceFor(String key) throws OpenFailedException {
        try {
            byte[] decoded = HiddenService.decodeOnion(key);
            return new HiddenService(config, decoded);
        } catch (TorException e) {
            throw new OpenFailedException("Failed to decode onion address hidden service" + " : " + e.getMessage());
        }
    }

    private @Nullable HiddenServiceCircuit openRendezvousCircuit(HiddenService hs, HSDescriptor descriptor) {
        RendezvousCircuitBuilder builder = new RendezvousCircuitBuilder(directory, circuitManager, hs, descriptor);
        try {
            return builder.call();
        } catch (Exception e) {
            return null;
        }
    }
}
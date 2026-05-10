package com.subgraph.orchid.hiddenservice;

import com.subgraph.orchid.circuits.Circuit;
import com.subgraph.orchid.circuits.CircuitManagerImpl;
import com.subgraph.orchid.circuits.HiddenServiceCircuit;
import com.subgraph.orchid.circuits.InternalCircuit;
import com.subgraph.orchid.directory.Directory;
import com.subgraph.orchid.exceptions.TorException;
import com.subgraph.orchid.router.Router;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.Callable;

public class RendezvousCircuitBuilder implements Callable<HiddenServiceCircuit> {
    private static final Logger log = LoggerFactory.getLogger(RendezvousCircuitBuilder.class);
    private final Directory directory;

    private final CircuitManagerImpl circuitManager;
    private final HiddenService hiddenService;
    private final HSDescriptor serviceDescriptor;

    public RendezvousCircuitBuilder(Directory directory, CircuitManagerImpl circuitManager, HiddenService hiddenService, HSDescriptor descriptor) {
        this.directory = directory;
        this.circuitManager = circuitManager;
        this.hiddenService = hiddenService;
        this.serviceDescriptor = descriptor;
    }

    @Override
    public HiddenServiceCircuit call() throws Exception {
        log.debug("Opening rendezvous circuit for hidden service.");

        InternalCircuit rendezvous = circuitManager.getCleanInternalCircuit();
        log.debug("Establishing rendezvous for hidden service.");
        RendezvousProcessor rp = new RendezvousProcessor(rendezvous);
        if (!rp.establishRendezvous()) {
            rendezvous.markForClose();
            return null;
        }

        log.debug("Opening introduction circuit for hidden service.");
        IntroductionProcessor introductionProcessor = openIntroduction();
        if (introductionProcessor == null) {
            log.info("Failed to open connection to any introduction point");
            rendezvous.markForClose();
            return null;
        }

        log.debug("Sending introduce cell for hidden service.");


//        boolean icResult = introductionProcessor.sendIntroduce(introductionProcessor.getServiceKey(), kex.getPublicKeyBytes(), rp.getCookie(), rp.getRendezvousRouter());
//        introductionProcessor.markCircuitForClose();
//        if (!icResult) {
//            rendezvous.markForClose();
//            return null;
//        }
//        log.debug("Processing RV2 for hidden service.");
//        HiddenServiceCircuit hsc = rp.processRendezvous2(kex);
//        if (hsc == null) {
//            rendezvous.markForClose();
//        }

        log.debug("Rendezvous circuit opened for hidden service.");
        return null;
    }

    private @Nullable IntroductionProcessor openIntroduction() {
        for (IntroductionPoint ip : serviceDescriptor.getShuffledIntroductionPoints()) {
            Circuit circuit = attemptOpenIntroductionCircuit(ip);
            if (circuit != null) {
                return new IntroductionProcessor(hiddenService, circuit, ip);
            }
        }
        return null;
    }

    private @Nullable Circuit attemptOpenIntroductionCircuit(@NotNull IntroductionPoint ip) {
        Router r = directory.getRouterByIdentity(ip.getIdentity());
        if (r == null) {
            return null;
        }

        try {
            InternalCircuit circuit = circuitManager.getCleanInternalCircuit();
            return circuit.cannibalizeToIntroductionPoint(r);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (TorException e) {
            log.error("cannibalizeTo() failed : ", e);
        }

        return null;
    }
}
package com.subgraph.orchid.hiddenservice;

import com.subgraph.orchid.Stream;
import com.subgraph.orchid.circuits.CircuitManagerImpl;
import com.subgraph.orchid.circuits.InternalCircuit;
import com.subgraph.orchid.directory.DirectoryCircuit;
import com.subgraph.orchid.document.DocumentFieldParserImpl;
import com.subgraph.orchid.downloader.request.TorHttpClient;
import com.subgraph.orchid.downloader.request.TorRequest;
import com.subgraph.orchid.exceptions.OpenFailedException;
import com.subgraph.orchid.exceptions.StreamConnectFailedException;
import com.subgraph.orchid.exceptions.TorException;
import com.subgraph.orchid.parsing.DocumentParsingResultHandler;
import com.subgraph.orchid.router.Router;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.nio.ByteBuffer;
import java.util.List;
import java.util.concurrent.TimeoutException;

public class HSDescriptorDownloader {
    private static final Logger log = LoggerFactory.getLogger(HSDescriptorDownloader.class);
    private final HiddenService hiddenService;
    private final CircuitManagerImpl circuitManager;
    private final List<HSDescriptorDirectory> directories;

    public HSDescriptorDownloader(HiddenService hiddenService, CircuitManagerImpl circuitManager, List<HSDescriptorDirectory> directories) {
        this.hiddenService = hiddenService;
        this.circuitManager = circuitManager;
        this.directories = directories;
    }

    public HSDescriptor downloadDescriptor() {
        for (HSDescriptorDirectory d : directories) {
            HSDescriptor descriptor = downloadDescriptorFrom(d);
            if (descriptor != null) {
                return descriptor;
            }
        }
        // All directories failed
        return null;
    }

    private @Nullable HSDescriptor downloadDescriptorFrom(@NotNull HSDescriptorDirectory dd) {
        log.debug("Downloading descriptor from {}", dd.directory());

        try (Stream stream = openHSDirectoryStream(dd.directory())) {
            ByteBuffer response = TorHttpClient.sendGetRequest(TorRequest.get(URI.create("/tor/rendezvous2/" + dd.descriptorId().toBase32())));
            return readDocument(dd, response);
        } catch (Exception e) {
            log.error("Error download hidden service desciptor: ", e);
        }

        return null;
    }

    private Stream openHSDirectoryStream(Router directory) throws TimeoutException, InterruptedException, OpenFailedException {
        InternalCircuit circuit = circuitManager.getCleanInternalCircuit();

        try {
            final DirectoryCircuit dc = circuit.cannibalizeToDirectory(directory);
            return dc.openDirectoryStream(10000, true);
        } catch (StreamConnectFailedException e) {
            circuit.markForClose();
            throw new OpenFailedException("Failed to open directory stream");
        } catch (TorException e) {
            circuit.markForClose();
            throw new OpenFailedException("Failed to extend circuit to HS directory: " + e.getMessage());
        }
    }

    private HSDescriptor readDocument(HSDescriptorDirectory dd, ByteBuffer body) {
        DocumentFieldParserImpl fieldParser = new DocumentFieldParserImpl(body);
        HSDescriptorParser parser = new HSDescriptorParser(hiddenService, fieldParser, hiddenService.getAuthenticationCookie());
        DescriptorParseResult result = new DescriptorParseResult(dd);
        parser.parse(result);
        return result.getDescriptor();
    }

    private static class DescriptorParseResult implements DocumentParsingResultHandler<HSDescriptor> {
        private final HSDescriptorDirectory dd;
        private HSDescriptor descriptor;

        public DescriptorParseResult(HSDescriptorDirectory dd) {
            this.dd = dd;
        }

        public HSDescriptor getDescriptor() {
            return descriptor;
        }

        @Override
        public void documentParsed(HSDescriptor document) {
            this.descriptor = document;
        }

        @Override
        public void documentInvalid(HSDescriptor document, String message) {
            log.warn("Invalid HS descriptor document received from {} for descriptor {}", dd.directory(), dd.descriptorId());
        }

        @Override
        public void parsingError(String message) {
            log.error("Failed to parse HS descriptor document received from {} for descriptor {} : {}", dd.directory(), dd.descriptorId(), message);
        }
    }
}
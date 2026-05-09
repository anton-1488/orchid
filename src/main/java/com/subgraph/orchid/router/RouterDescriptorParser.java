package com.subgraph.orchid.router;

import com.subgraph.orchid.crypto.TorSignature;
import com.subgraph.orchid.data.BandwidthHistory;
import com.subgraph.orchid.exceptions.TorParsingException;
import com.subgraph.orchid.parsing.*;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Instant;

public class RouterDescriptorParser implements DocumentParser<RouterDescriptor> {
    private static final Logger log = LoggerFactory.getLogger(RouterDescriptorParser.class);
    private final DocumentFieldParser fieldParser;
    private final boolean verifySignatures;
    private RouterDescriptorImpl currentDescriptor;
    private DocumentParsingResultHandler<RouterDescriptor> resultHandler;

    public RouterDescriptorParser(DocumentFieldParser fieldParser, boolean verifySignatures) {
        this.fieldParser = fieldParser;
        this.fieldParser.setHandler(createParsingHandler());
        this.fieldParser.setRecognizeOpt();
        this.verifySignatures = verifySignatures;
    }

    @Contract(value = " -> new", pure = true)
    private @NotNull DocumentParsingHandler createParsingHandler() {
        return new DocumentParsingHandler() {
            @Override
            public void endOfDocument() {
            }

            @Override
            public void parseKeywordLine() {
                processKeywordLine();
            }
        };
    }

    /**
     * dirspec.txt (1.2)
     * When interpreting a Document, software MUST ignore any KeywordLine that
     * starts with a keyword it doesn't recognize;
     */
    private void processKeywordLine() {
        RouterDescriptorKeyword keyword = RouterDescriptorKeyword.findKeyword(fieldParser.getCurrentKeyword());
        if (!keyword.equals(RouterDescriptorKeyword.UNKNOWN_KEYWORD)) {
            processKeyword(keyword);
        }
    }

    private void startNewDescriptor() {
        fieldParser.resetRawDocument();
        fieldParser.startSignedEntity();
        currentDescriptor = new RouterDescriptorImpl();
    }

    @Override
    public boolean parse(DocumentParsingResultHandler<RouterDescriptor> resultHandler) {
        this.resultHandler = resultHandler;
        startNewDescriptor();
        try {
            fieldParser.processDocument();
            return true;
        } catch (TorParsingException e) {
            resultHandler.parsingError(e.getMessage());
            return false;
        }
    }

    @Override
    public DocumentParsingResult<RouterDescriptor> parse() {
        BasicDocumentParsingResult<RouterDescriptor> result = new BasicDocumentParsingResult<>();
        parse(result);
        return result;
    }

    private void processKeyword(@NotNull RouterDescriptorKeyword keyword) {
        fieldParser.verifyExpectedArgumentCount(keyword.getKeyword(), keyword.getArgumentCount());
        switch (keyword) {
            case ROUTER:
                processRouter();
                return;
            case BANDWIDTH:
                processBandwidth();
                break;
            case PLATFORM:
                currentDescriptor.setPlatform(fieldParser.parseConcatenatedString());
                break;
            case PUBLISHED:
                currentDescriptor.setPublished(fieldParser.parseTimestamp());
                break;
            case FINGERPRINT:
                currentDescriptor.setFingerprint(fieldParser.parseFingerprint());
                break;
            case HIBERNATING:
                //FIXME: return method parseBoolean to field parser
                currentDescriptor.setHibernating(fieldParser.parseBoolean());
                break;
            case UPTIME:
                currentDescriptor.setUptime(fieldParser.parseInteger());
                break;
            case ONION_KEY:
                currentDescriptor.setOnionKey(fieldParser.parsePublicKey());
                break;
            case NTOR_ONION_KEY:
                currentDescriptor.setNtorOnionKey(fieldParser.parseNtorPublicKey());
                break;
            case SIGNING_KEY:
                currentDescriptor.setIdentityKey(fieldParser.parsePublicKey());
                break;
            case ROUTER_SIGNATURE:
                processSignature();
                break;
            case ACCEPT:
                currentDescriptor.addAcceptRule(fieldParser.parseString());
                break;
            case REJECT:
                currentDescriptor.addRejectRule(fieldParser.parseString());
                break;
            case CONTACT:
                currentDescriptor.setContact(fieldParser.parseConcatenatedString());
                break;
            case FAMILY:
                while (fieldParser.argumentsRemaining() > 0)
                    currentDescriptor.addFamilyMember(fieldParser.parseString());
                break;
            case EVENTDNS:
                if (fieldParser.parseBoolean()) {
                    currentDescriptor.setEventDNS();
                }
                break;
            case PROTOCOLS:
                processProtocols();
                break;
            case CACHES_EXTRA_INFO:
                currentDescriptor.setCachesExtraInfo();
                break;
            case HIDDEN_SERVICE_DIR:
                currentDescriptor.setHiddenServiceDir();
                break;
            case ALLOW_SINGLE_HOP_EXITS:
                currentDescriptor.setAllowSingleHopExits();
                break;
            case EXTRA_INFO_DIGEST:
                currentDescriptor.setExtraInfoDigest(fieldParser.parseHexDigest());
                break;
            case READ_HISTORY:
                currentDescriptor.setReadHistory(parseHistory());
                break;
            case WRITE_HISTORY:
                currentDescriptor.setWriteHistory(parseHistory());
                break;
        }
    }

    private @NotNull BandwidthHistory parseHistory() {
        Instant ts = fieldParser.parseTimestamp();
        String nsec = fieldParser.parseString();
        fieldParser.parseString();
        int interval = fieldParser.parseInteger(nsec.substring(1));
        BandwidthHistory history = new BandwidthHistory(ts, interval);
        if (fieldParser.argumentsRemaining() == 0) {
            return history;
        }
        String[] samples = fieldParser.parseString().split(",");
        for (String s : samples) {
            history.addSample(fieldParser.parseInteger(s));
        }
        return history;
    }

    /**
     * 2.1 SOCKSPort is deprecated and should always be 0
     */
    private void processRouter() {
        currentDescriptor.setNickname(fieldParser.parseNickname());
        currentDescriptor.setAddress(fieldParser.parseAddress());
        currentDescriptor.setRouterPort(fieldParser.parsePort());
        fieldParser.parsePort();
        currentDescriptor.setDirectoryPort(fieldParser.parsePort());
    }

    private boolean verifyCurrentDescriptor(TorSignature signature) {
        if (verifySignatures && !fieldParser.verifySignedEntity(currentDescriptor.getIdentityKey(), signature)) {
            resultHandler.documentInvalid(currentDescriptor, "Signature failed.");
            log.warn("Signature failed for router: {}", currentDescriptor.getNickname());
            return false;
        }
        currentDescriptor.setValidSignature();
        if (!currentDescriptor.isValidDocument()) {
            resultHandler.documentInvalid(currentDescriptor, "Router data invalid");
            log.warn("Router data invalid for router: {}", currentDescriptor.getNickname());
        }
        return currentDescriptor.isValidDocument();
    }

    private void processBandwidth() {
        int average = fieldParser.parseInteger();
        int burst = fieldParser.parseInteger();
        int observed = fieldParser.parseInteger();
        currentDescriptor.setBandwidthValues(average, burst, observed);
    }

    private void processProtocols() {
        String kw = fieldParser.parseString();
        if (!kw.equals("Link")) {
            throw new TorParsingException("Expected 'Link' token in protocol line got: " + kw);
        }
        while (true) {
            kw = fieldParser.parseString();
            if (kw.equals("Circuit")) {
                break;
            }
            currentDescriptor.addLinkProtocolVersion(fieldParser.parseInteger(kw));
        }
        while (fieldParser.argumentsRemaining() > 0) {
            currentDescriptor.addCircuitProtocolVersion(fieldParser.parseInteger());
        }
    }

    private void processSignature() {
        fieldParser.endSignedEntity();
        currentDescriptor.setDescriptorHash(fieldParser.getSignatureMessageDigest().getHexDigest());
        TorSignature signature = fieldParser.parseSignature();
        currentDescriptor.setRawDocumentData(fieldParser.getRawDocument());

        if (verifyCurrentDescriptor(signature)) {
            resultHandler.documentParsed(currentDescriptor);
        }
        startNewDescriptor();
    }
}
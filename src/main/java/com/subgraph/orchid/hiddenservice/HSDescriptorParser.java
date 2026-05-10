package com.subgraph.orchid.hiddenservice;

import com.subgraph.orchid.crypto.TorSignature;
import com.subgraph.orchid.document.DocumentFieldParserImpl;
import com.subgraph.orchid.exceptions.HSAuthenticationException;
import com.subgraph.orchid.exceptions.TorParsingException;
import com.subgraph.orchid.parsing.*;
import org.bouncycastle.util.encoders.Base64;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.ByteBuffer;

public class HSDescriptorParser implements DocumentParser<HSDescriptor> {
    private static final Logger log = LoggerFactory.getLogger(HSDescriptorParser.class);
    private final DocumentFieldParser fieldParser;
    private final HSDescriptor descriptor;
    private final HSAuthentication authentication;

    private DocumentParsingResultHandler<HSDescriptor> resultHandler;

    public HSDescriptorParser(HiddenService hiddenService, DocumentFieldParser fieldParser) {
        this(hiddenService, fieldParser, null);
    }

    public HSDescriptorParser(HiddenService hiddenService, DocumentFieldParser fieldParser, HSDescriptorCookie cookie) {
        this.fieldParser = fieldParser;
        this.fieldParser.setHandler(createParsingHandler());
        this.descriptor = new HSDescriptor(hiddenService);
        this.authentication = new HSAuthentication(cookie);
    }

    @Contract(value = " -> new", pure = true)
    private @NotNull DocumentParsingHandler createParsingHandler() {
        return new DocumentParsingHandler() {
            @Override
            public void parseKeywordLine() {
                processKeywordLine();
            }

            @Override
            public void endOfDocument() {
            }
        };
    }

    @Override
    public boolean parse(DocumentParsingResultHandler<HSDescriptor> resultHandler) {
        this.resultHandler = resultHandler;
        fieldParser.startSignedEntity();
        try {
            fieldParser.processDocument();
            return true;
        } catch (TorParsingException e) {
            resultHandler.parsingError(e.getMessage());
            return false;
        }
    }

    @Override
    public DocumentParsingResult<HSDescriptor> parse() {
        final BasicDocumentParsingResult<HSDescriptor> result = new BasicDocumentParsingResult<>();
        parse(result);
        return result;
    }

    private void processKeywordLine() {
        final HSDescriptorKeyword keyword = HSDescriptorKeyword.findKeyword(fieldParser.getCurrentKeyword());
        if (!keyword.equals(HSDescriptorKeyword.UNKNOWN_KEYWORD)) {
            processKeyword(keyword);
        }
    }

    private void processKeyword(@NotNull HSDescriptorKeyword keyword) {
        switch (keyword) {
            case RENDEZVOUS_SERVICE_DESCRIPTOR:
                descriptor.setDescriptorId(fieldParser.parseBase32Digest());
                break;
            case VERSION:
                if (fieldParser.parseInteger() != 2) {
                    throw new TorParsingException("Unexpected Descriptor version");
                }
                break;
            case PERMANENT_KEY:
                descriptor.setPermanentKey(fieldParser.parsePublicKey());
                break;
            case SECRET_ID_PART:
                descriptor.setSecretIdPart(fieldParser.parseBase32Digest());
                break;
            case PUBLICATION_TIME:
                descriptor.setPublicationTime(fieldParser.parseTimestamp());
                break;
            case PROTOCOL_VERSIONS:
                descriptor.setProtocolVersions(fieldParser.parseIntegerList());
                break;
            case INTRODUCTION_POINTS:
                processIntroductionPoints();
                break;
            case SIGNATURE:
                processSignature();
                break;
            case UNKNOWN_KEYWORD:
                break;
        }
    }

    private void processIntroductionPoints() {
        DocumentObject ob = fieldParser.parseObject();
        ByteBuffer buffer = createIntroductionPointBuffer(ob);
        IntroductionPointParser parser = new IntroductionPointParser(new DocumentFieldParserImpl(buffer));
        parser.parse(new DocumentParsingResultHandler<>() {
            @Override
            public void documentParsed(IntroductionPoint document) {
                log.debug("Adding intro point {}", document.getIdentity());
                descriptor.addIntroductionPoint(document);
            }

            @Override
            public void documentInvalid(IntroductionPoint document, String message) {
                log.warn("Invalid introduction point received");
            }

            @Override
            public void parsingError(String message) {
                log.error("Error parsing introduction points: {}", message);
            }
        });
    }

    private @NotNull ByteBuffer createIntroductionPointBuffer(@NotNull DocumentObject ob) {
        byte[] content = Base64.decode(ob.getContent(false));
        if (content[0] == 'i') {
            return ByteBuffer.wrap(content);
        } else {
            try {
                byte[] decrypted = authentication.decryptIntroductionPoints(content);
                return ByteBuffer.wrap(decrypted);
            } catch (HSAuthenticationException e) {
                throw new TorParsingException("Failed to decrypt introduction points: " + e.getMessage());
            }
        }
    }

    private void processSignature() {
        fieldParser.endSignedEntity();
        TorSignature signature = fieldParser.parseSignature();
        if (!fieldParser.verifySignedEntity(descriptor.getPermanentKey(), signature)) {
            resultHandler.documentInvalid(descriptor, "Signature verification failed");
            log.warn("Signature failed for descriptor: {}", descriptor.getDescriptorId().toBase32());
            return;
        }
        resultHandler.documentParsed(descriptor);
    }
}
package com.subgraph.orchid.hiddenservice;

import com.subgraph.orchid.data.HexDigest;
import com.subgraph.orchid.exceptions.TorParsingException;
import com.subgraph.orchid.parsing.*;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

public class IntroductionPointParser implements DocumentParser<IntroductionPoint> {
    private final DocumentFieldParser fieldParser;

    private DocumentParsingResultHandler<IntroductionPoint> resultHandler;
    private IntroductionPoint currentIntroductionPoint;

    public IntroductionPointParser(DocumentFieldParser fieldParser) {
        this.fieldParser = fieldParser;
        this.fieldParser.setHandler(createParsingHandler());
    }

    @Override
    public boolean parse(DocumentParsingResultHandler<IntroductionPoint> resultHandler) {
        this.resultHandler = resultHandler;
        try {
            fieldParser.processDocument();
            return true;
        } catch (TorParsingException e) {
            resultHandler.parsingError(e.getMessage());
            return false;
        }
    }

    @Override
    public DocumentParsingResult<IntroductionPoint> parse() {
        BasicDocumentParsingResult<IntroductionPoint> result = new BasicDocumentParsingResult<>();
        parse(result);
        return result;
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
                validateAndReportIntroductionPoint(currentIntroductionPoint);
            }
        };
    }

    private void resetIntroductionPoint(HexDigest identity) {
        validateAndReportIntroductionPoint(currentIntroductionPoint);
        currentIntroductionPoint = new IntroductionPoint(identity);
    }

    private void validateAndReportIntroductionPoint(IntroductionPoint introductionPoint) {
        if (introductionPoint == null) {
            return;
        }

        if (introductionPoint.isValidDocument()) {
            resultHandler.documentParsed(introductionPoint);
        } else {
            resultHandler.documentInvalid(introductionPoint, "Invalid introduction point");
        }
    }

    private void processKeywordLine() {
        IntroductionPointKeyword keyword = IntroductionPointKeyword.findKeyword(fieldParser.getCurrentKeyword());
        if (!keyword.equals(IntroductionPointKeyword.UNKNOWN_KEYWORD)) {
            processKeyword(keyword);
        }
    }

    private void processKeyword(@NotNull IntroductionPointKeyword keyword) {
        switch (keyword) {
            case INTRO_AUTHENTICATION:
                break;
            case INTRODUCTION_POINT:
                resetIntroductionPoint(fieldParser.parseBase32Digest());
                break;
            case IP_ADDRESS:
                if (currentIntroductionPoint != null) {
                    currentIntroductionPoint.setAddress(fieldParser.parseAddress());
                }
                break;
            case ONION_KEY:
                if (currentIntroductionPoint != null) {
                    currentIntroductionPoint.setOnionKey(fieldParser.parsePublicKey());
                }
                break;
            case ONION_PORT:
                if (currentIntroductionPoint != null) {
                    currentIntroductionPoint.setOnionPort(fieldParser.parsePort());
                }
                break;
            case SERVICE_KEY:
                if (currentIntroductionPoint != null) {
                    currentIntroductionPoint.setServiceKey(fieldParser.parsePublicKey());
                }
                break;
        }
    }
}
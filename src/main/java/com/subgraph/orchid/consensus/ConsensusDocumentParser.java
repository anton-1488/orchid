package com.subgraph.orchid.consensus;

import com.subgraph.orchid.document.ConsensusDocument;
import com.subgraph.orchid.exceptions.TorParsingException;
import com.subgraph.orchid.parsing.*;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ConsensusDocumentParser implements DocumentParser<ConsensusDocument> {
    // dir-spec.txt 3.2
    // Unlike other formats described above, an SP in these documents must be a
    // single space character (hex 20).
    private final static String ITEM_DELIMITER = " ";
    private static final Logger log = LoggerFactory.getLogger(ConsensusDocumentParser.class);

    private final PreambleSectionParser preambleParser;
    private final AuthoritySectionParser authorityParser;
    private final RouterStatusSectionParser routerStatusParser;
    private final FooterSectionParser footerParser;
    private final DocumentFieldParser fieldParser;
    private final ConsensusDocumentImpl document;
    private DocumentSection currentSection = DocumentSection.PREAMBLE;
    private DocumentParsingResultHandler<ConsensusDocument> resultHandler;

    public ConsensusDocumentParser(DocumentFieldParser fieldParser) {
        this.fieldParser = fieldParser;
        initializeParser();

        document = new ConsensusDocumentImpl();
        preambleParser = new PreambleSectionParser(fieldParser, document);
        authorityParser = new AuthoritySectionParser(fieldParser, document);
        routerStatusParser = new RouterStatusSectionParser(fieldParser, document);
        footerParser = new FooterSectionParser(fieldParser, document);
    }

    private void initializeParser() {
        fieldParser.resetRawDocument();
        fieldParser.setHandler(createParsingHandler());
        fieldParser.setDelimiter(ITEM_DELIMITER);
        fieldParser.setSignatureIgnoreToken("directory-signature");
        fieldParser.startSignedEntity();
    }

    @Override
    public boolean parse(DocumentParsingResultHandler<ConsensusDocument> resultHandler) {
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
    public DocumentParsingResult<ConsensusDocument> parse() {
        BasicDocumentParsingResult<ConsensusDocument> result = new BasicDocumentParsingResult<>();
        parse(result);
        return result;
    }

    @Contract(value = " -> new", pure = true)
    private @NotNull DocumentParsingHandler createParsingHandler() {
        return new DocumentParsingHandler() {
            @Override
            public void endOfDocument() {
                document.setRawDocumentData(fieldParser.getRawDocument());
                resultHandler.documentParsed(document);
                log.debug("Finished parsing status document.");
            }

            @Override
            public void parseKeywordLine() {
                processKeywordLine();
            }
        };
    }

    private void processKeywordLine() {
        DocumentSection newSection = null;
        while (currentSection != DocumentSection.NO_SECTION) {
            newSection = switch (currentSection) {
                case PREAMBLE -> preambleParser.parseKeywordLine();
                case AUTHORITY -> authorityParser.parseKeywordLine();
                case ROUTER_STATUS -> routerStatusParser.parseKeywordLine();
                case FOOTER -> footerParser.parseKeywordLine();
                default -> newSection;
            };
            if (newSection == currentSection) {
                return;
            }
            currentSection = newSection;
        }
    }

    public enum DocumentSection {NO_SECTION, PREAMBLE, AUTHORITY, ROUTER_STATUS, FOOTER}
}
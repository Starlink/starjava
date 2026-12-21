package uk.ac.starlink.util;

import java.util.logging.Logger;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.parsers.SAXParserFactory;
import javax.xml.transform.Source;
import javax.xml.transform.sax.SAXSource;
import javax.xml.transform.stream.StreamSource;
import org.xml.sax.SAXException;
import org.xml.sax.XMLReader;

/**
 * Supplies XML parser factories that do not read external entities.
 *
 * <p>A document can declare an external entity whose content comes from
 * a file or URL, so a parser that expands such entities while reading
 * a document from an untrusted source may read local files or make
 * network requests on that document's behalf (an XML External Entity,
 * or XXE, attack).
 * The factories returned here are configured so that their parsers
 * do not expand external general or parameter entities,
 * and do not read an external DTD unless they are validating.
 * Internal entities are still expanded, and a validating parser
 * still reads the DTD it validates against, through any
 * entity resolver installed on it (such as {@link StarEntityResolver}).
 * A non-validating parser therefore does not see default attribute
 * values that only an external DTD supplies.
 *
 * <p>Callers may configure the returned factories further
 * (namespace awareness, validation and so on) before use.
 * If the underlying JAXP implementation does not recognise one of the
 * features set here, a warning is logged and the factory is returned
 * without it.
 *
 * @author   Tim Jenness
 */
public class SafeXml {

    private static final Logger logger_ =
        Logger.getLogger( "uk.ac.starlink.util" );

    /** Private constructor prevents instantiation. */
    private SafeXml() {
    }

    /**
     * Returns a new SAX parser factory whose parsers do not read
     * external entities.
     *
     * @return  new SAX parser factory
     */
    public static SAXParserFactory createSAXParserFactory() {
        SAXParserFactory spfact = SAXParserFactory.newInstance();
        try {
            spfact.setFeature(
                "http://xml.org/sax/features/external-general-entities",
                false );
        }
        catch ( ParserConfigurationException | SAXException e ) {
            warnFeature( "external-general-entities", e );
        }
        try {
            spfact.setFeature(
                "http://xml.org/sax/features/external-parameter-entities",
                false );
        }
        catch ( ParserConfigurationException | SAXException e ) {
            warnFeature( "external-parameter-entities", e );
        }
        try {
            spfact.setFeature(
                "http://apache.org/xml/features/nonvalidating/load-external-dtd",
                false );
        }
        catch ( ParserConfigurationException | SAXException e ) {
            warnFeature( "load-external-dtd", e );
        }
        return spfact;
    }

    /**
     * Returns a new DOM document builder factory whose builders do not
     * read external entities.
     *
     * @return  new document builder factory
     */
    public static DocumentBuilderFactory createDocumentBuilderFactory() {
        DocumentBuilderFactory dbfact = DocumentBuilderFactory.newInstance();
        try {
            dbfact.setFeature(
                "http://xml.org/sax/features/external-general-entities",
                false );
        }
        catch ( ParserConfigurationException e ) {
            warnFeature( "external-general-entities", e );
        }
        try {
            dbfact.setFeature(
                "http://xml.org/sax/features/external-parameter-entities",
                false );
        }
        catch ( ParserConfigurationException e ) {
            warnFeature( "external-parameter-entities", e );
        }
        try {
            dbfact.setFeature(
                "http://apache.org/xml/features/nonvalidating/load-external-dtd",
                false );
        }
        catch ( ParserConfigurationException e ) {
            warnFeature( "load-external-dtd", e );
        }
        return dbfact;
    }

    /**
     * Returns a new namespace-aware, non-validating XML reader
     * that does not read external entities.
     *
     * @return  new XML reader
     * @throws  SAXException  if no reader can be created
     */
    public static XMLReader createXMLReader() throws SAXException {
        SAXParserFactory spfact = createSAXParserFactory();
        spfact.setNamespaceAware( true );
        spfact.setValidating( false );
        try {
            return spfact.newSAXParser().getXMLReader();
        }
        catch ( ParserConfigurationException e ) {
            throw new SAXException( e.getMessage(), e );
        }
    }

    /**
     * Returns a source equivalent to a given one that will be parsed,
     * if it needs parsing, without reading external entities.
     * A {@link StreamSource}, or a {@link SAXSource} with no XML reader
     * of its own, is turned into a SAXSource using a reader from
     * {@link #createXMLReader}; other sources, which either need no
     * parsing or bring their own parser, are returned unchanged.
     *
     * @param  src  source
     * @return  source that will not be parsed with external entities,
     *          or <code>src</code> itself
     * @throws  SAXException  if no reader can be created
     */
    public static Source toSafeSource( Source src ) throws SAXException {
        if ( src instanceof StreamSource ||
             src instanceof SAXSource &&
             ((SAXSource) src).getXMLReader() == null ) {
            SAXSource saxsrc =
                new SAXSource( createXMLReader(),
                               SAXSource.sourceToInputSource( src ) );
            saxsrc.setSystemId( src.getSystemId() );
            return saxsrc;
        }
        else {
            return src;
        }
    }

    /**
     * Logs a warning that a parser feature could not be set.
     *
     * @param  feature  short name of the feature
     * @param  e   exception reporting the failure
     */
    private static void warnFeature( String feature, Exception e ) {
        logger_.warning( "XML parser does not support disabling "
                       + feature + ": " + e );
    }
}

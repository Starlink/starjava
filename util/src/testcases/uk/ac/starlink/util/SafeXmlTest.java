package uk.ac.starlink.util;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.StringReader;
import java.io.Writer;
import javax.xml.parsers.SAXParserFactory;
import javax.xml.transform.stream.StreamSource;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.xml.sax.Attributes;
import org.xml.sax.InputSource;
import org.xml.sax.SAXParseException;
import org.xml.sax.XMLReader;
import org.xml.sax.helpers.DefaultHandler;

public class SafeXmlTest extends TestCase {

    private static final String SECRET = "not-for-the-document";
    private File secretFile_;
    private File dtdFile_;

    public SafeXmlTest( String name ) {
        super( name );
    }

    @Override
    public void setUp() throws IOException {
        secretFile_ = File.createTempFile( "secret", ".txt" );
        write( secretFile_, SECRET );
        dtdFile_ = File.createTempFile( "doc", ".dtd" );
        write( dtdFile_, "<!ELEMENT doc (#PCDATA)>\n"
                       + "<!ATTLIST doc dflt CDATA \"from-dtd\">\n" );
    }

    @Override
    public void tearDown() {
        secretFile_.delete();
        dtdFile_.delete();
    }

    public void testSAXParser() throws Exception {
        assertEquals( "", saxText( externalEntityDoc() ) );
        assertEquals( "inner", saxText( internalEntityDoc() ) );
    }

    public void testDocumentBuilder() throws Exception {
        assertEquals( "", domText( externalEntityDoc() ) );
        assertEquals( "inner", domText( internalEntityDoc() ) );
    }

    public void testXMLReader() throws Exception {
        XMLReader rdr = SafeXml.createXMLReader();
        TextHandler handler = new TextHandler();
        rdr.setContentHandler( handler );
        rdr.parse( new InputSource( new StringReader( externalEntityDoc() ) ) );
        assertEquals( "", handler.text_.toString() );
    }

    public void testSourceReader() throws Exception {
        Node node = new SourceReader()
                   .getDOM( new StreamSource(
                                new StringReader( externalEntityDoc() ) ) );
        Element el = node instanceof Document
                   ? ((Document) node).getDocumentElement()
                   : (Element) node;
        assertEquals( "", el.getTextContent() );
    }

    public void testExternalDtd() throws Exception {
        String doc = "<!DOCTYPE doc SYSTEM '" + dtdFile_.toURI() + "'>"
                   + "<doc>text</doc>";

        /* A non-validating parser does not read the external DTD. */
        TextHandler handler = saxParse( doc, false );
        assertEquals( "text", handler.text_.toString() );
        assertNull( handler.dflt_ );
        assertEquals( 0, handler.nError_ );

        /* A validating parser reads it and validates against it. */
        handler = saxParse( doc, true );
        assertEquals( "text", handler.text_.toString() );
        assertEquals( "from-dtd", handler.dflt_ );
        assertEquals( 0, handler.nError_ );
    }

    private String externalEntityDoc() {
        return "<!DOCTYPE doc [<!ENTITY ext SYSTEM '" + secretFile_.toURI()
             + "'>]><doc>&ext;</doc>";
    }

    private static String internalEntityDoc() {
        return "<!DOCTYPE doc [<!ENTITY int 'inner'>]><doc>&int;</doc>";
    }

    private static String saxText( String doc ) throws Exception {
        return saxParse( doc, false ).text_.toString();
    }

    private static TextHandler saxParse( String doc, boolean validating )
            throws Exception {
        SAXParserFactory spfact = SafeXml.createSAXParserFactory();
        spfact.setValidating( validating );
        TextHandler handler = new TextHandler();
        spfact.newSAXParser()
              .parse( new InputSource( new StringReader( doc ) ), handler );
        return handler;
    }

    private static String domText( String doc ) throws Exception {
        return SafeXml.createDocumentBuilderFactory()
              .newDocumentBuilder()
              .parse( new InputSource( new StringReader( doc ) ) )
              .getDocumentElement()
              .getTextContent();
    }

    private static void write( File file, String content ) throws IOException {
        try ( Writer out = new FileWriter( file ) ) {
            out.write( content );
        }
    }

    private static class TextHandler extends DefaultHandler {
        final StringBuilder text_ = new StringBuilder();
        String dflt_;
        int nError_;
        @Override
        public void startElement( String uri, String localName, String qName,
                                  Attributes atts ) {
            dflt_ = atts.getValue( "dflt" );
        }
        @Override
        public void characters( char[] ch, int start, int length ) {
            text_.append( ch, start, length );
        }
        @Override
        public void error( SAXParseException e ) {
            nError_++;
        }
    }
}

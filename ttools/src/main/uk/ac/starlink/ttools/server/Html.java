package uk.ac.starlink.ttools.server;

/**
 * Utilities for writing HTML responses from the STILTS servlets.
 *
 * @author   Tim Jenness
 * @since    17 Dec 2026
 */
final class Html {

    /**
     * Private constructor prevents instantiation.
     */
    private Html() {
    }

    /**
     * Escapes a plain text string for use in HTML output,
     * either as element content or as a quoted attribute value.
     * The characters <code>&amp;</code>, <code>&lt;</code>,
     * <code>&gt;</code>, <code>"</code> and <code>'</code>
     * are replaced by character references.
     *
     * @param  text  input text, may be null
     * @return   escaped text; the empty string if <code>text</code> is null
     */
    static String escape( String text ) {
        if ( text == null ) {
            return "";
        }
        int leng = text.length();
        StringBuilder sbuf = new StringBuilder( leng );
        for ( int i = 0; i < leng; i++ ) {
            char c = text.charAt( i );
            switch ( c ) {
                case '&':
                    sbuf.append( "&amp;" );
                    break;
                case '<':
                    sbuf.append( "&lt;" );
                    break;
                case '>':
                    sbuf.append( "&gt;" );
                    break;
                case '"':
                    sbuf.append( "&quot;" );
                    break;
                case '\'':
                    sbuf.append( "&#39;" );
                    break;
                default:
                    sbuf.append( c );
            }
        }
        return sbuf.toString();
    }
}

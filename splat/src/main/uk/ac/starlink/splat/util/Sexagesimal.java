package uk.ac.starlink.splat.util;

import java.util.StringTokenizer;

import uk.ac.starlink.ast.SkyFrame;

/**
 * Reads and writes the right ascension and declination text of the query
 * panels' RA and Dec fields.
 * <p>
 * The text is up to three fields separated by any mix of colons and
 * spaces (hours or degrees, minutes, seconds), or a single number.
 * A single right ascension with a decimal point is in degrees, as the
 * fields' tool tips say, and one without is in hours. AST's
 * {@link SkyFrame#unformat} reads a single right ascension as hours
 * whether or not it has a decimal point, and reads fractional minutes,
 * so it is not used for reading.
 */
public class Sexagesimal
{
    /**
     * Class of static methods, so no public constructor.
     */
    private Sexagesimal()
    {
        //  Do nothing.
    }

    /**
     * Read a right ascension, given as "h:m:s", "h m s", "h:m", hours
     * without a decimal point, or degrees with a decimal point.
     *
     * @param s the text to read
     * @return the right ascension in hours
     * @throws NumberFormatException if a field is not a number
     * @throws RuntimeException if the text holds no fields
     */
    public static double parseHours( String s )
    {
        double[] vals = new double[3];
        int n = readFields( s, vals );
        if ( n >= 2 ) {
            return combine( vals );
        }
        if ( s.indexOf( '.' ) != -1 ) {
            return vals[0] / 15.0;
        }
        return vals[0];
    }

    /**
     * Read a declination, given as "d:m:s", "d m s", "d:m" or degrees.
     *
     * @param s the text to read
     * @return the declination in degrees
     * @throws NumberFormatException if a field is not a number
     * @throws RuntimeException if the text holds no fields
     */
    public static double parseDegrees( String s )
    {
        double[] vals = new double[3];
        int n = readFields( s, vals );
        if ( n >= 2 ) {
            return combine( vals );
        }
        return vals[0];
    }

    /**
     * Format a sky position as a right ascension "hh:mm:ss.sss" and a
     * declination "+d:mm:ss.ss", using AST.
     *
     * @param raDegrees the right ascension in degrees
     * @param decDegrees the declination in degrees
     * @return two element array of the formatted right ascension and
     *         declination
     */
    public static String[] format( double raDegrees, double decDegrees )
    {
        SkyFrame frame = new SkyFrame();
        frame.setFormat( 1, "zhms.3" );
        frame.setFormat( 2, "+dms.2" );
        return new String[] {
            frame.format( 1, Math.toRadians( raDegrees ) ),
            frame.format( 2, Math.toRadians( decDegrees ) )
        };
    }

    /**
     * Read up to three numeric fields separated by colons or spaces.
     * Any fields after the third are ignored.
     *
     * @param s the text to read
     * @param vals three element array to receive the fields, zero for
     *        those not given
     * @return the number of fields read, one to three
     * @throws NumberFormatException if a field is not a number
     * @throws RuntimeException if the text holds no fields
     */
    private static int readFields( String s, double[] vals )
    {
        StringTokenizer tok = new StringTokenizer( s, ": " );
        int n = 0;
        while ( n < 3 && tok.hasMoreTokens() ) {
            vals[n++] = Double.parseDouble( tok.nextToken() );
        }
        if ( n == 0 ) {
            throw new RuntimeException( "Expected a string of the form " +
                                        "hh:mm:ss.sss, but got: '" + s + "'" );
        }
        return n;
    }

    /**
     * Combine the fields of a value given in two or three fields. The
     * minutes are truncated to a whole number. The value is negative when
     * the first field is negative, including minus zero, so "-00:30"
     * is minus a half.
     *
     * @param vals the hours or degrees, minutes and seconds
     * @return the value
     */
    private static double combine( double[] vals )
    {
        double first = vals[0];
        double rest = ( vals[2] / 60.0 + (int) vals[1] ) / 60.0;
        if ( first < 0.0 || isMinusZero( first ) ) {
            return first - rest;
        }
        return (int) first + rest;
    }

    /**
     * Return whether a value is minus zero.
     *
     * @param value the value
     * @return true if value is -0.0
     */
    private static boolean isMinusZero( double value )
    {
        return value == 0.0 &&
               Double.doubleToRawLongBits( value ) != Double.doubleToRawLongBits( 0.0 );
    }
}

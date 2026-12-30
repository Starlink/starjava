package uk.ac.starlink.table.join;

import junit.framework.TestCase;

public class EllipseCartesianTest extends TestCase {

    /** Orientation is documented as anticlockwise from the X axis. */
    public void testOrientation() {
        MatchKit kit = new EllipseCartesianMatchEngine.InDegrees( 1 )
                      .createMatchKitFactory().get();
        Object[] ellipse = tuple( 0, 0, 2, 0.1, 30 );
        double c = Math.cos( Math.PI / 6 );
        double s = Math.sin( Math.PI / 6 );
        assertEquals( 0.5, kit.matchScore( ellipse, tuple( c, s, 0, 0, 0 ) ),
                      1e-10 );
        assertTrue( kit.matchScore( ellipse, tuple( c, -s, 0, 0, 0 ) ) < 0 );
        assertTrue( kit.matchScore( ellipse, tuple( c, s, .1, .1, 0 ) ) >= 0 );
        assertTrue( kit.matchScore( ellipse, tuple( c, -s, .1, .1, 0 ) ) < 0 );
    }

    private static Object[] tuple( double... values ) {
        Object[] tuple = new Object[ values.length ];
        for ( int i = 0; i < values.length; i++ ) {
            tuple[ i ] = Double.valueOf( values[ i ] );
        }
        return tuple;
    }
}

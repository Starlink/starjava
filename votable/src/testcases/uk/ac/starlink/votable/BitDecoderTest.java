package uk.ac.starlink.votable;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.util.Arrays;
import junit.framework.TestCase;

public class BitDecoderTest extends TestCase {

    public void testBits() throws IOException {
        Decoder scalar = Decoder.makeDecoder( "bit", new long[ 0 ], null );
        assertEquals( Boolean.TRUE, scalar.decodeString( "1" ) );
        assertEquals( Boolean.FALSE, scalar.decodeString( "0" ) );
        assertEquals( Boolean.TRUE, scalar.decodeStream( stream( 0x80 ) ) );
        assertEquals( Boolean.TRUE, scalar.decodeStream( stream( 0x08 ) ) );
        assertEquals( Boolean.FALSE, scalar.decodeStream( stream( 0 ) ) );

        boolean[] bits = { true, false, true };
        Decoder fixed = Decoder.makeDecoder( "bit", new long[] { 3 }, null );
        Decoder vari = Decoder.makeDecoder( "bit", new long[] { -1 }, null );
        for ( String txt : new String[] { "101", "1 0 1", " 1 01 " } ) {
            assertTrue( Arrays.equals( bits,
                                       (boolean[]) fixed.decodeString( txt )));
            assertTrue( Arrays.equals( bits,
                                       (boolean[]) vari.decodeString( txt ) ));
        }
        assertTrue( Arrays.equals( bits, (boolean[])
                                         fixed.decodeStream( stream( 0xa0 ))));
    }

    private static DataInputStream stream( int b ) {
        return new DataInputStream(
                   new ByteArrayInputStream( new byte[] { (byte) b } ) );
    }
}

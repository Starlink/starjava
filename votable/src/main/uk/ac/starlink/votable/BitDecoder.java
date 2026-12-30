package uk.ac.starlink.votable;

import java.io.DataInput;
import java.io.IOException;

/**
 * Decoder for bit vectors.  Stream decoding is special, but string
 * decoding works like a numeric type.  This isn't mandated in the
 * VOTable document, but one of the example documents out there
 * "heteroVOTable.xml" features a string-encoded bit vector.
 *
 * @author   Mark Taylor (Starlink)
 */
class BitDecoder extends NumericDecoder {

    BitDecoder( Class<?> clazz, long[] arraysize ) {
        // The third argument is not used, since skipStream is overridden.
        super( clazz, arraysize, -1 );
    }

    BitDecoder( long[] arraysize ) {
        this( boolean[].class, arraysize );
    }

    public boolean isNull( Object array, int index ) {
        return false;
    }

    public Object decodeStream( DataInput strm ) throws IOException {
        int num = getNumItems( strm );
        boolean[] result = new boolean[ num ];
        int ibit = 0;
        int b = 0;
        for ( int i = 0; i < num; i++ ) {
            if ( ibit == 0 ) {
                ibit = 8;
                b = strm.readByte();
            }
            result[ i ] = ( b & 0x80 ) != 0;
            b = b << 1;
            ibit--;
        }
        return packageArray( result );
    }

    /**
     * The TABLEDATA representation of a bit array is a sequence of
     * "0" and "1" characters; separators are optional.
     */
    @Override
    public Object decodeString( String txt ) {
        StringBuilder sbuf = new StringBuilder();
        for ( int i = 0; i < txt.length(); i++ ) {
            char c = txt.charAt( i );
            if ( ! Character.isWhitespace( c ) ) {
                sbuf.append( c );
            }
        }
        int nbit = sbuf.length();
        boolean[] result = new boolean[ numCells( nbit ) ];
        for ( int i = 0; i < Math.min( nbit, result.length ); i++ ) {
            result[ i ] = sbuf.charAt( i ) == '1';
        }
        return packageArray( result );
    }

    @Override
    public void skipStream( DataInput strm ) throws IOException {
        int num = getNumItems( strm );
        skipBytes( strm, ( num + 7 ) / 8 );
    }

    void setNullValue( String txt ) {
        // no action
    }
    void setBad1( Object array, int index ) {
        // no action
    }
    void decodeStream1( Object array, int index, DataInput strm ) {
        throw new AssertionError( "Can't get here" );
    }

    Object getEmptyArray( int size ) {
        return new boolean[ size ];
    }

    void decodeString1( Object array, int index, String txt ) {
        ((boolean[]) array)[ index ] = txt.length() > 0
                                    && txt.charAt( 0 ) == '1';
    }

    static BitDecoder createScalarBitDecoder() {
        return new BitDecoder( Boolean.class, SCALAR_SIZE ) {
            /**
             * A single bit should be the most significant one of its byte
             * with zero padding, but astropy (at least up to v8.0)
             * writes 0x08 for true, so accept any non-zero byte.
             */
            @Override
            public Object decodeStream( DataInput strm ) throws IOException {
                return Boolean.valueOf( strm.readByte() != 0 );
            }
            Object packageArray( Object array ) {
                boolean[] arr = (boolean[]) array;
                return isNull( arr, 0 ) ? null : Boolean.valueOf( arr[ 0 ] );
            }
        };
    }
}

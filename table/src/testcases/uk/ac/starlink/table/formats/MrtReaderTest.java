package uk.ac.starlink.table.formats;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import junit.framework.TestCase;
import uk.ac.starlink.table.StarTable;
import uk.ac.starlink.table.StoragePolicy;
import uk.ac.starlink.table.Tables;
import uk.ac.starlink.util.ByteArrayDataSource;

public class MrtReaderTest extends TestCase {

    public void testBlanks() throws IOException {
        String sep = "----------------------------------------"
                   + "----------------------------------------";
        StarTable table = readTable(
            "Title: Test",
            "Authors: Nobody",
            "Table: test",
            sep.replace( '-', '=' ),
            "Byte-by-byte Description of file: test.txt",
            sep,
            "   Bytes Format Units  Label  Explanations",
            sep,
            "   1-  5 F5.2   mag    x      ?=0 Extinction",
            "   7- 11 F5.1   mag    y      ?=-9 Index",
            "  13- 16 I4     ---    n      ?=1 Number",
            "  18- 37 A20    ---    Name   Name of object",
            sep,
            " 0.53  -9.5   12 NGC 1234            ",
            " 0.00  -9.0    1 M 31"
        );
        assertEquals( 2, table.getRowCount() );
        double x = ((Number) table.getCell( 0, 0 )).doubleValue();
        double y = ((Number) table.getCell( 0, 1 )).doubleValue();
        assertEquals( 0.53, x, 1e-6 );
        assertEquals( -9.5, y, 1e-6 );
        assertEquals( 12, ((Number) table.getCell( 0, 2 )).intValue() );
        assertEquals( "NGC 1234", table.getCell( 0, 3 ) );
        for ( int ic = 0; ic < 3; ic++ ) {
            assertTrue( Tables.isBlank( table.getCell( 1, ic ) ) );
        }
        assertEquals( "M 31", table.getCell( 1, 3 ) );
    }

    private static StarTable readTable( String... lines ) throws IOException {
        byte[] buf = ( String.join( "\n", lines ) + "\n" )
                    .getBytes( StandardCharsets.US_ASCII );
        return Tables.randomTable(
            new MrtTableBuilder()
           .makeStarTable( new ByteArrayDataSource( "test", buf ), true,
                           StoragePolicy.PREFER_MEMORY ) );
    }
}

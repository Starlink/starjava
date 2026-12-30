package uk.ac.starlink.table.formats;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import junit.framework.TestCase;
import uk.ac.starlink.table.StarTable;
import uk.ac.starlink.table.StoragePolicy;
import uk.ac.starlink.table.Tables;
import uk.ac.starlink.util.ByteArrayDataSource;

public class IpacReaderTest extends TestCase {

    public void testNegativeNull() throws IOException {
        StarTable table = readTable(
            "|--n--|flux    |name    |",
            "|int  |double  |char    |",
            "|-----|erg s-1 |        |",
            "| -9  |-99.0   |null    |",
            "  9    -99.0    a       ",
            "  -9    99.0    null    ",
            "  1 ",
            ""
        );
        assertEquals( 3, table.getRowCount() );
        assertEquals( "n", table.getColumnInfo( 0 ).getName() );
        assertEquals( "erg s-1", table.getColumnInfo( 1 ).getUnitString() );
        assertEquals( Integer.valueOf( 9 ), table.getCell( 0, 0 ) );
        assertTrue( Tables.isBlank( table.getCell( 0, 1 ) ) );
        assertEquals( "a", table.getCell( 0, 2 ) );
        assertTrue( Tables.isBlank( table.getCell( 1, 0 ) ) );
        assertEquals( Double.valueOf( 99 ), table.getCell( 1, 1 ) );
        assertTrue( Tables.isBlank( table.getCell( 1, 2 ) ) );
        assertEquals( Integer.valueOf( 1 ), table.getCell( 2, 0 ) );
        assertTrue( Tables.isBlank( table.getCell( 2, 1 ) ) );
    }

    private static StarTable readTable( String... lines ) throws IOException {
        byte[] buf = ( String.join( "\n", lines ) + "\n" )
                    .getBytes( StandardCharsets.US_ASCII );
        return Tables.randomTable(
            new IpacTableBuilder()
           .makeStarTable( new ByteArrayDataSource( "test", buf ), true,
                           StoragePolicy.PREFER_MEMORY ) );
    }
}

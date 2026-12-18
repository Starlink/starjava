package uk.ac.starlink.ttools.task;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.nio.file.Files;
import junit.framework.TestCase;
import uk.ac.starlink.table.StarTable;
import uk.ac.starlink.table.StarTableFactory;
import uk.ac.starlink.table.StarTableOutput;

public class TableFactoryParameterTest extends TestCase {

    public TableFactoryParameterTest( String name ) {
        super( name );
    }

    public void testDirs() throws Exception {
        File root = Files.createTempDirectory( "tfp" ).toFile();
        File inner = new File( root, "inner" );
        File sub = new File( inner, "sub" );
        assertTrue( sub.mkdirs() );
        File[] files = {
            new File( inner, "t.fits" ),
            new File( root, "outside.fits" ),
            new File( sub, "deep.fits" ),
        };
        try {
            StarTable table =
                new StarTableFactory().makeStarTable( ":loop:3" );
            StarTableOutput sto = new StarTableOutput();
            for ( File f : files ) {
                sto.writeStarTable( table, f.toString(), "fits" );
            }
            StarTableFactory tfact =
                TableFactoryParameter
               .createTableFactory( "dirs:" + inner.toString() );

            assertEquals( 3, tfact.makeStarTable( "t.fits" ).getRowCount() );
            assertEquals( 5, tfact.makeStarTable( ":loop:5" ).getRowCount() );

            assertNotFound( tfact, "../outside.fits" );
            assertNotFound( tfact, files[ 1 ].getAbsolutePath() );
            assertNotFound( tfact, "sub/deep.fits" );
            assertNotFound( tfact, "sub" );
            assertNotFound( tfact, "." );
            assertNotFound( tfact, ".." );
            assertNotFound( tfact, "" );
            assertNotFound( tfact, "missing.fits" );
        }
        finally {
            for ( File f : files ) {
                f.delete();
            }
            sub.delete();
            inner.delete();
            root.delete();
        }
    }

    private static void assertNotFound( StarTableFactory tfact, String loc )
            throws IOException {
        try {
            tfact.makeStarTable( loc );
            fail( "Table found for " + loc );
        }
        catch ( FileNotFoundException e ) {
            // expected
        }
    }
}

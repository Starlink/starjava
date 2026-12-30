package uk.ac.starlink.fits;

import java.io.IOException;
import java.util.logging.Level;
import junit.framework.TestCase;
import uk.ac.starlink.table.ColumnInfo;
import uk.ac.starlink.table.RowListStarTable;
import uk.ac.starlink.table.StarTable;
import uk.ac.starlink.table.Tables;
import uk.ac.starlink.util.LogUtils;

public class ColFitsBlankTest extends TestCase {

    public ColFitsBlankTest() {
        LogUtils.getLogger( "uk.ac.starlink.fits" ).setLevel( Level.SEVERE );
    }

    public void testBlankFloatArrays() throws IOException {
        ColumnInfo fxInfo = new ColumnInfo( "fx", float[].class, null );
        fxInfo.setShape( new int[] { 2 } );
        ColumnInfo dxInfo = new ColumnInfo( "dx", double[].class, null );
        dxInfo.setShape( new int[] { 2 } );
        ColumnInfo fvInfo = new ColumnInfo( "fv", float[].class, null );
        fvInfo.setShape( new int[] { -1 } );
        ColumnInfo dvInfo = new ColumnInfo( "dv", double[].class, null );
        dvInfo.setShape( new int[] { -1 } );

        RowListStarTable in =
            new RowListStarTable( new ColumnInfo[] {
                fxInfo, dxInfo, fvInfo, dvInfo,
            } );
        in.addRow( new Object[] {
            new float[] { 1.5f, 2.5f },
            new double[] { 1.5, 2.5 },
            new float[] { 1.5f, 2.5f, 3.5f },
            new double[] { 1.5, 2.5, 3.5 },
        } );
        in.addRow( new Object[] {
            null,
            null,
            new float[] { 4.5f },
            new double[] { 4.5 },
        } );
        in.addRow( new Object[] {
            new float[] { 5.5f, Float.NaN },
            new double[] { 5.5, Double.NaN },
            null,
            null,
        } );

        FitsTableWriter writer = new FitsTableWriter();
        writer.setColfits( true );
        StarTable out = Tables.randomTable(
            SerializerTest.roundTrip( in, writer, new ColFitsTableBuilder() ) );
        assertEquals( 3, out.getRowCount() );

        float[] fx0 = (float[]) out.getCell( 0, 0 );
        assertEquals( 1.5f, fx0[ 0 ] );
        assertEquals( 2.5f, fx0[ 1 ] );
        float[] fx1 = (float[]) out.getCell( 1, 0 );
        assertTrue( Float.isNaN( fx1[ 0 ] ) );
        assertTrue( Float.isNaN( fx1[ 1 ] ) );
        float[] fx2 = (float[]) out.getCell( 2, 0 );
        assertEquals( 5.5f, fx2[ 0 ] );
        assertTrue( Float.isNaN( fx2[ 1 ] ) );

        double[] dx1 = (double[]) out.getCell( 1, 1 );
        assertTrue( Double.isNaN( dx1[ 0 ] ) );
        assertTrue( Double.isNaN( dx1[ 1 ] ) );
        double[] dx2 = (double[]) out.getCell( 2, 1 );
        assertEquals( 5.5, dx2[ 0 ] );
        assertTrue( Double.isNaN( dx2[ 1 ] ) );

        float[] fv1 = (float[]) out.getCell( 1, 2 );
        assertEquals( 4.5f, fv1[ 0 ] );
        assertTrue( Float.isNaN( fv1[ 1 ] ) );
        assertTrue( Float.isNaN( fv1[ 2 ] ) );
        float[] fv2 = (float[]) out.getCell( 2, 2 );
        assertTrue( Float.isNaN( fv2[ 0 ] ) );
        assertTrue( Float.isNaN( fv2[ 1 ] ) );
        assertTrue( Float.isNaN( fv2[ 2 ] ) );

        double[] dv1 = (double[]) out.getCell( 1, 3 );
        assertEquals( 4.5, dv1[ 0 ] );
        assertTrue( Double.isNaN( dv1[ 1 ] ) );
        assertTrue( Double.isNaN( dv1[ 2 ] ) );
        double[] dv2 = (double[]) out.getCell( 2, 3 );
        assertTrue( Double.isNaN( dv2[ 0 ] ) );
        assertTrue( Double.isNaN( dv2[ 1 ] ) );
        assertTrue( Double.isNaN( dv2[ 2 ] ) );
    }
}

package uk.ac.starlink.ttools.func;

import java.io.IOException;
import java.net.URL;
import java.util.BitSet;
import java.util.Arrays;
import java.util.logging.Level;
import uk.ac.starlink.table.RowSequence;
import uk.ac.starlink.table.StarTable;
import uk.ac.starlink.table.StarTableFactory;
import uk.ac.starlink.table.StoragePolicy;
import uk.ac.starlink.table.Tables;
import uk.ac.starlink.task.TaskException;
import uk.ac.starlink.ttools.task.MapEnvironment;
import uk.ac.starlink.ttools.task.TablePipe;
import uk.ac.starlink.util.LogUtils;
import uk.ac.starlink.util.TestCase;
import uk.ac.starlink.util.URLDataSource;

public class XpTest extends TestCase {

    static {
        LogUtils.getLogger( "uk.ac.starlink.parquet" )
                .setLevel( Level.WARNING );
    }

    public void testSampleDr3() throws IOException {
        StarTableFactory tfact = new StarTableFactory( false );
        tfact.setStoragePolicy( StoragePolicy.PREFER_MEMORY );
        String baseName = "Gaia_DR3_65196370900147968";
        Class<?> clazz = getClass();
        StarTable continuous =
            tfact.makeStarTable(
                new URLDataSource( clazz.getResource( baseName
                                                    + "-continuous.vot" ) ),
                "votable" );
        StarTable sampled =
            tfact.makeStarTable(
                new URLDataSource( clazz.getResource( baseName
                                                    + "-sampled.vot" ) ),
                "votable" );
        Object[] crow0;
        try ( RowSequence crseq = continuous.getRowSequence() ) {
            crseq.next();
            crow0 = crseq.getRow();
            assertFalse( crseq.next() );
        }
        double[] bpCoeffs = (double[]) crow0[ 9 ];
        float[] bpCoeffErrs = (float[]) crow0[ 10 ];
        float[] bpCoeffCorrs = (float[]) crow0[ 11 ];
        double[] rpCoeffs = (double[]) crow0[ 21 ];
        float[] rpCoeffErrs = (float[]) crow0[ 22 ];
        float[] rpCoeffCorrs = (float[]) crow0[ 23 ];

        XpSpectrumSampler sampler = XpSpectrumSampler.DR3;
        assertEquals( 343, sampler.getSampleCount() );
        assertEquals( 55, sampler.getBaseCountBp() );
        assertEquals( 55, sampler.getBaseCountRp() );
        double[] wavelengths = sampler.getWavelengths();
        double[] xpCalc = sampler.xpSampleFluxes( bpCoeffs, -1, rpCoeffs, -1 );
        float[] xpErrCalc =
            sampler.xpSampleFluxErrors( bpCoeffErrs, bpCoeffCorrs, 55,
                                        rpCoeffErrs, rpCoeffCorrs, 55 );
        assertArrayEquals( wavelengths, Gaia.XP_SAMPLED_WAVELENGTHS_DR3 );
        assertArrayEquals( xpCalc,
                           Gaia.xpSampledFluxesDr3( bpCoeffs, -1,
                                                    rpCoeffs, -1 ) );
        assertArrayEquals( xpErrCalc,
                     Gaia.xpSampledErrorsDr3( bpCoeffErrs, bpCoeffCorrs, -1,
                                              rpCoeffErrs, rpCoeffCorrs, -1 ) );
        int irow = 0;
        try ( RowSequence csseq = sampled.getRowSequence() ) {
            while ( csseq.next() ) {
                Object[] row = csseq.getRow();
                double lambda = ((Number) row[ 0 ]).doubleValue();
                double flux = ((Number) row[ 1 ]).doubleValue();
                double fluxErr = ((Number) row[ 2 ]).doubleValue();
                assertEquals( lambda, wavelengths[ irow ] );
                assertRelEquals( flux, xpCalc[ irow ], 1e-5 );
                assertRelEquals( fluxErr, xpErrCalc[ irow ], 1e-5 );
                irow++;
            }
        }
        assertEquals( wavelengths.length, irow );

        // Fails because BP base count differs between DR3 (55) and DR4 (51)
        XpSpectrumSampler wrongSampler = XpSpectrumSampler.DR4;
        assertNull( wrongSampler.xpSampleFluxes( bpCoeffs, -1, rpCoeffs, -1 ) );
        assertNull( wrongSampler
                   .xpSampleFluxErrors( bpCoeffErrs, bpCoeffCorrs, -1,
                                        rpCoeffErrs, rpCoeffCorrs, -1 ) );
    }

    public void testSampleDr4() throws IOException {
        StarTableFactory tfact = new StarTableFactory( false );
        tfact.setStoragePolicy( StoragePolicy.PREFER_MEMORY );
        String baseName = "Gaia_DR4_214025886878973056";
        Class<?> clazz = getClass();
        StarTable continuous =
            tfact.makeStarTable(
                new URLDataSource( clazz.getResource( baseName
                                                    + "-continuous.vot" ) ),
                "votable" );
        StarTable sampled =
            tfact.makeStarTable(
                new URLDataSource( clazz.getResource( baseName
                                                    + "-sampled.vot" ) ),
                "votable" );
        Object[] crow0;
        try ( RowSequence crseq = continuous.getRowSequence() ) {
            crseq.next();
            crow0 = crseq.getRow();
            assertFalse( crseq.next() );
        }
        double[] bpCoeffs = (double[]) crow0[ 9 ];
        float[] bpCoeffErrs = (float[]) crow0[ 10 ];
        float[] bpCoeffCorrs = (float[]) crow0[ 11 ];
        double[] rpCoeffs = (double[]) crow0[ 21 ];
        float[] rpCoeffErrs = (float[]) crow0[ 22 ];
        float[] rpCoeffCorrs = (float[]) crow0[ 23 ];
        Object[] srow0;
        try ( RowSequence srseq = sampled.getRowSequence() ) {
            srseq.next();
            srow0 = srseq.getRow();
            assertFalse( srseq.next() );
        }
        double[] fluxes = (double[]) srow0[ 1 ];
        double[] fluxErrs = (double[]) srow0[ 2 ];

        XpSpectrumSampler sampler = XpSpectrumSampler.DR4;
        assertEquals( 343, sampler.getSampleCount() );
        assertEquals( 51, sampler.getBaseCountBp() );
        assertEquals( 55, sampler.getBaseCountRp() );
        double[] wavelengths = sampler.getWavelengths();
        double[] xpCalc = sampler.xpSampleFluxes( bpCoeffs, -1, rpCoeffs, -1 );
        float[] xpErrCalc =
            sampler.xpSampleFluxErrors( bpCoeffErrs, bpCoeffCorrs, 51,
                                        rpCoeffErrs, rpCoeffCorrs, 55 );
        assertArrayEquals( wavelengths, Gaia.XP_SAMPLED_WAVELENGTHS_DR4 );
        assertArrayEquals( xpCalc,
                           Gaia.xpSampledFluxesDr4( bpCoeffs, -1,
                                                    rpCoeffs, -1 ) );
        assertArrayEquals( xpErrCalc,
                     Gaia.xpSampledErrorsDr4( bpCoeffErrs, bpCoeffCorrs, -1,
                                              rpCoeffErrs, rpCoeffCorrs, -1 ) );
        int ng = wavelengths.length;
        assertEquals( ng, xpCalc.length );
        assertEquals( ng, xpErrCalc.length );
        for ( int ig = 0; ig < ng; ig++ ) {
            assertRelEquals( fluxes[ ig ], xpCalc[ ig ], 1e-10 );
            assertRelEquals( fluxErrs[ ig ], xpErrCalc[ ig ], 1e-7 );
        }

        // Fails because BP base count differs between DR3 (55) and DR4 (51)
        XpSpectrumSampler wrongSampler = XpSpectrumSampler.DR3;
        assertNull( wrongSampler.xpSampleFluxes( bpCoeffs, -1, rpCoeffs, -1 ) );
        assertNull( wrongSampler
                   .xpSampleFluxErrors( bpCoeffErrs, bpCoeffCorrs, -1,
                                        rpCoeffErrs, rpCoeffCorrs, -1 ) );
    }

    public void testSamplesDr4() throws IOException {
        StarTableFactory tfact = new StarTableFactory( false );
        tfact.setStoragePolicy( StoragePolicy.PREFER_MEMORY );
        Class<?> clazz = getClass();
        URL inUrl = clazz.getResource( "input_subsample.parquet" );
        URL outUrl = clazz.getResource( "output_subsample.parquet" );
        StarTable continuous =
            tfact.makeStarTable( new URLDataSource( inUrl ), "parquet" );
        StarTable sampled =
            tfact.makeStarTable( new URLDataSource( outUrl ), "parquet" );
        XpSpectrumSampler sampler = XpSpectrumSampler.DR4;
        BitSet inFlags = new BitSet();
        try ( RowSequence crseq = continuous.getRowSequence();
              RowSequence srseq = sampled.getRowSequence() ) {
            while ( crseq.next() ) {
                assertTrue( srseq.next() );
                Object[] crow = crseq.getRow();
                Object[] srow = srseq.getRow();
                double[] bpCoeffs = (double[]) crow[ 9 ];
                float[] bpCoeffErrs = (float[]) crow[ 10 ];
                float[] bpCoeffCorrs = (float[]) crow[ 11 ];
                double[] rpCoeffs = (double[]) crow[ 21 ];
                float[] rpCoeffErrs = (float[]) crow[ 22 ];
                float[] rpCoeffCorrs = (float[]) crow[ 23 ];
                double[] fluxes = (double[]) srow[ 1 ];
                double[] fluxErrs = (double[]) srow[ 2 ];
                double[] wavelengths = sampler.getWavelengths();
                inFlags.set( ( bpCoeffs == null ? 0 : 1 )
                           | ( rpCoeffs == null ? 0 : 2 ) );
                double[] xpCalc =
                    sampler.xpSampleFluxes( bpCoeffs, -1, rpCoeffs, -1 );
                float[] xpErrCalc =
                    sampler.xpSampleFluxErrors( bpCoeffErrs, bpCoeffCorrs, -1,
                                                rpCoeffErrs, rpCoeffCorrs, -1 );
                int ng = wavelengths.length;
                assertEquals( ng, xpCalc.length );
                assertEquals( ng, xpErrCalc.length );
                for ( int ig = 0; ig < ng; ig++ ) {
                    assertRelEquals( fluxes[ ig ], xpCalc[ ig ], 1e-10 );
                    assertRelEquals( fluxErrs[ ig ], xpErrCalc[ ig ], 1e-5 );
                }
            }
            assertTrue( inFlags.get( 1 ) );
            assertTrue( inFlags.get( 2 ) );
            assertTrue( inFlags.get( 3 ) );
            assertFalse( inFlags.get( 0 ) );
        }
    }

    public void testTruncated() throws IOException, TaskException {

        // Tests that basis truncation in the XpSampled{Fluxes,Errors}Dr4
        // gives the same results as the reference GaiaXPy implementation does.
        // I've also checked this by eye to see that the results are
        // significantly different than if the truncation is not applied.
        StarTableFactory tfact = new StarTableFactory( false );
        tfact.setStoragePolicy( StoragePolicy.PREFER_MEMORY );
        Class<?> clazz = getClass();

        // This file was created in GaiaXPy 3.0.0 with the command:
        // calibrate("xp03.xml", truncation=True, input_correction=False,
        //           with_correlation=False, release="dr4",
        //           basis_type="basic", sampling=np.arange(336,1021,2))
        StarTable gxpyIn =
            tfact
           .makeStarTable( new URLDataSource(
                               clazz.getResource( "xp03_gaiaxpy.xml" ) ),
                           "votable" );
        MapEnvironment env1 =
            new MapEnvironment()
           .setValue( "in", gxpyIn )
           .setValue( "cmd", "keepcols 'flux flux_error'" );
        new TablePipe().createExecutable( env1 ).execute();
        StarTable gxpyOut =
            Tables.randomTable( env1.getOutputTable( "omode"  ) );

        // This file was created by taking the first three rows of
        // XpSummary_000_001_001.parquet, downloaded from
        // https://cdn.gea.esac.esa.int/?prefix=
        //    Gaia/gdr4/Spectroscopy/XpSummary/data/region=000/sector_001/
        StarTable in =
            tfact
           .makeStarTable( new URLDataSource(
                               clazz.getResource( "xp03.xml" ) ),
                           "votable" );
        MapEnvironment env2 =
            new MapEnvironment()
           .setValue( "in", in )
           .setValue( "cmd",
                "addcol trunc_fluxes "
              + "xpSampledFluxesDr4(bp_coefficients,bp_n_relevant_bases,"
              +                    "rp_coefficients,rp_n_relevant_bases);"
              + "addcol trunc_errors "
              + "xpSampledErrorsDr4(bp_coefficient_errors,"
              +                    "bp_coefficient_correlations,"
              +                    "bp_n_relevant_bases,"
              +                    "rp_coefficient_errors,"
              +                    "rp_coefficient_correlations,"
              +                    "rp_n_relevant_bases);"
              + "keepcols 'trunc_fluxes trunc_errors'" );
        new TablePipe().createExecutable( env2 ).execute();
        StarTable stiltsOut =
            Tables.randomTable( env2.getOutputTable( "omode"  ) );

        for ( int ir = 0; ir < 3; ir++ ) {
            Object[] srow = stiltsOut.getRow( ir );
            Object[] prow = gxpyOut.getRow( ir );
            double[] sfluxes = ((double[]) srow[ 0 ]);
            double[] pfluxes = ((double[]) prow[ 0 ]);
            float[] serrors = ((float[]) srow[ 1 ]);
            float[] perrors = ((float[]) prow[ 1 ]);
            for ( int is = 0; is < 343; is++ ) {
                assertEquals( 1.0, sfluxes[ is ] / pfluxes[ is ], 1e-7 );
                assertEquals( 1.0f, serrors[ is ] / perrors[ is ], 1e-5 );
            }
        }
    }

    private void assertRelEquals( double expected, double value, double tol ) {
        if ( Double.isNaN( expected ) ) {
            assertTrue( Double.isNaN( value ) );
        }
        else {
            assertEquals( 1.0, value / expected, tol );
        }
    }
}

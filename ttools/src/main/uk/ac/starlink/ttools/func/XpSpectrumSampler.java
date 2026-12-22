package uk.ac.starlink.ttools.func;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.net.URL;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.DoubleStream;

/**
 * Converts Gaia continuous BP and RP spectra to XP sampled spectra.
 * This uses coefficients and algorithm derived from the DR3 paper
 * by Montegriffo et al.
 *
 * @see <a href="https://doi.org/10.1051/0004-6361/202243880"
 *         >Montegriffo et al., "Gaia Data Release 3: External calibration
 *          of BP/RP low-resolution spectroscopic data", A&amp;A 674, A3
 *          (2023)</a>
 * @see <a href="https://www.cosmos.esa.int/web/gaia/dr3-xpmergexpsampling"
 *         >Gaia DR3 XP-MERGE/XP-SAMPLING TABLES</a>
 */
class XpSpectrumSampler {

    private final long solutionId_;
    private final int bpNbase_;
    private final int rpNbase_;
    private final int nSample_;
    private final double[] wavelengths_;
    private final double[][] bpMatrix_;
    private final double[][] rpMatrix_;
    private final double[] bpMerge_;
    private final double[] rpMerge_;

    private static final Logger logger_ =
        Logger.getLogger( "uk.ac.starlink.ttools.func" );

    /** Instance for DR3 spectra. */
    public static final XpSpectrumSampler DR3 = createDr3Sampler();

    /** Instance for DR4 spectra. */
    public static final XpSpectrumSampler DR4 = createDr4Sampler();

    /** Non-working instance. */
    public static final XpSpectrumSampler DUMMY = createDummySampler();

    /**
     * Constructor.
     *
     * @param   solutionId  AGIS solution ID
     * @param   nSample  number of wavelength grid points in sampled spectra
     * @param   wavelengths  nSample-element array giving sampled
     *                       wavelength grid coordinates (nm)
     * @param   bpNbase  number of inverted bases for BP
     * @param   rpNbase  number of inverted bases for RP
     * @param   bpMatrix   matrix[nSample][bpNbase] giving inverted bases for BP
     *                     sampled onto the default grid;
     *                     null elements indicate a row of zeros
     * @param   rpMatrix   matrix[nSample][rpNbase] giving inverted bases for RP
     *                     sampled onto the default grid;
     *                     null elements indicate a row of zeros
     * @param   bpMerge   nSample-element array giving weights of BP elements
     *                    sampled onto the default grid
     * @param   rpMerge   nSample-element array giving weights of BP elements
     *                    sampled onto the default grid
     */
    public XpSpectrumSampler( long solutionId, int nSample,
                              double[] wavelengths,
                              int bpNbase, int rpNbase,
                              double[][] bpMatrix, double[][] rpMatrix,
                              double[] bpMerge, double[] rpMerge ) {
        solutionId_ = solutionId;
        nSample_ = nSample;
        wavelengths_ = wavelengths;
        bpNbase_ = bpNbase;
        rpNbase_ = rpNbase;
        bpMatrix_ = bpMatrix;
        rpMatrix_ = rpMatrix;
        bpMerge_ = bpMerge;
        rpMerge_ = rpMerge;
    }

    /**
     * Returns the number of base coefficients in continuous BP spectra;
     *
     * @return   base count
     */
    public int getBaseCountBp() {
        return bpNbase_;
    }

    /**
     * Returns the number of base coefficients in continuous RP spectra;
     *
     * @return   base count
     */
    public int getBaseCountRp() {
        return rpNbase_;
    }

    /**
     * Returns the number of samples on the sampled wavelength grid.
     *
     * @param  wavelength sample count
     */
    public int getSampleCount() {
        return nSample_;
    }

    /**
     * Returns the wavelength coordinate values in nanometers
     * on the sampled grid
     *
     * @param   sampleCount-element array of wavelengths in nm
     */
    public double[] getWavelengths() {
        return wavelengths_.clone();
    }

    /**
     * Returns the Gaia solution ID for this sampler.
     *
     * @return  solution ID
     */
    public long getSolutionId() {
        return solutionId_;
    }

    /**
     * Calculates flux values sampled onto the default wavelength grid
     * from BP/RP base coefficient arrays as supplied from
     * the Gaia DataLink table XP_CONTINUOUS_MEAN_SPECTRUM.
     * The coefficients used may optionally be truncated to a given
     * number of bases.
     *
     * <p>The arguments correspond to columns
     * <code>bp/rp_coefficients</code>
     * in the DataLink table.
     *
     * @param  bpCoeffs  BP spectrum base coefficients
     * @param  bpNbase   number of BP bases to use, or -1 for model value
     * @param  rpCoeffs  RP spectrum base coefficients
     * @param  rpNbase   number of RP bases to use, or -1 for model value
     * @return   nSample-element merged XP sampled spectrum flux array
     *           in W.m**-2.nm**-1,
     *           or null for bad inputs
     */
    public double[] xpSampleFluxes( double[] bpCoeffs, int bpNbase,
                                    double[] rpCoeffs, int rpNbase ) {
        int bpNb = limitNbase( bpNbase, bpNbase_ );
        int rpNb = limitNbase( rpNbase, rpNbase_ );

        /* Validate inputs. */
        Status bpStatus = Status.arrayStatus( bpCoeffs, bpNbase_ );
        Status rpStatus = Status.arrayStatus( rpCoeffs, rpNbase_ );
        if ( bpStatus == Status.BAD || rpStatus == Status.BAD ) {
            return null;
        }
        boolean hasBp = bpStatus == Status.PRESENT;
        boolean hasRp = rpStatus == Status.PRESENT;
        if ( ! ( hasBp || hasRp ) ) {
            return null;
        }

        /* Calculate fluxes. */
        double[] sampled = new double[ nSample_ ];
        for ( int is = 0; is < nSample_; is++ ) {

            /* Resample coefficient to wavelength basis,
             * Montegriffo et al. eq (34). */
            double bpSample = 0;
            if ( hasBp ) {
                double[] bpRow = bpMatrix_[ is ];
                if ( bpRow != null ) {
                    for ( int ib = 0; ib < bpNb; ib++ ) {
                        bpSample += bpCoeffs[ ib ] * bpRow[ ib ];
                    }
                }
            }
            double rpSample = 0;
            if ( hasRp ) {
                double[] rpRow = rpMatrix_[ is ];
                if ( rpRow != null ) {
                    for ( int ib = 0; ib < rpNb; ib++ ) {
                        rpSample += rpCoeffs[ ib ] * rpRow[ ib ];
                    }
                }
            }

            /* Merge BP and RP.  This looks a bit strange, but it
             * generates the test data results supplied by CU5.
             * If both BP and RP are present, combine them using the
             * supplied merge coefficients;
             * if only one is present and it has a non-zero contribution
             * to the grid point, use that;
             * if no input has a non-zero contribution at this grid point,
             * the result is NaN. */
            double bpFactor = hasRp || bpMerge_[ is ] == 0 ? bpMerge_[ is ] : 1;
            double rpFactor = hasBp || rpMerge_[ is ] == 0 ? rpMerge_[ is ] : 1;
            double sample = 0;
            boolean hasData = false;
            if ( hasBp && bpFactor != 0 ) {
                sample += bpSample * bpFactor;
                hasData = true;
            }
            if ( hasRp && rpFactor != 0 ) {
                sample += rpSample * rpFactor;
                hasData = true;
            }
            sampled[ is ] = hasData ? sample : Double.NaN;
        }
        return sampled;
    }

    /**
     * Calculates flux error values sampled onto the default wavelength grid
     * from BP/RP base coefficient errors and sub-diagonal correlation
     * matrices as supplied from the Gaia DataLink table
     * XP_CONTINUOUS_MEAN_SPECTRUM.
     * The coefficients used may optionally be truncated to a given
     * number of bases.
     *
     * <p>The arguments correspond to columns
     * <code>bp/rp_coefficient_errors</code> and
     * <code>bp/rp_coefficient_correlations</code>
     * in the DataLink table.
     *
     * @param  bpCoeffErrs  array of BP coefficients
     * @param  bpCoeffCorrsSubdiag  correlation matrix for BP coefficients
     *                              in subdiagonal form
     * @param  bpNbase   number of BP bases to use, or -1 for model value
     * @param  rpCoeffErrs  array of RP coefficients
     * @param  bpCoeffCorrsSubdiag  correlation matrix for RP coefficients
     *                              in subdiagonal form
     * @param  rpNbase   number of RP bases to use, or -1 for model value
     * @return  nSample-element merged XP sampled flux error array
     *          in W.m**-2.nm**-1,
     *          or null for bad inputs
     */
    public float[] xpSampleFluxErrors( float[] bpCoeffErrs,
                                       float[] bpCoeffCorrsSubdiag,
                                       int bpNbase,
                                       float[] rpCoeffErrs,
                                       float[] rpCoeffCorrsSubdiag,
                                       int rpNbase ) {
        int bpNb = limitNbase( bpNbase, bpNbase_ );
        int rpNb = limitNbase( rpNbase, rpNbase_ );

        /* Validate inputs. */
        int nCorrSubdiagBp = bpNbase_ * ( bpNbase_ - 1 ) / 2;
        int nCorrSubdiagRp = rpNbase_ * ( rpNbase_ - 1 ) / 2;
        Status bpErrStatus = Status.arrayStatus( bpCoeffErrs, bpNbase_ );
        Status rpErrStatus = Status.arrayStatus( rpCoeffErrs, rpNbase_ );
        Status bpCorrStatus = Status.arrayStatus( bpCoeffCorrsSubdiag,
                                                  nCorrSubdiagBp );
        Status rpCorrStatus = Status.arrayStatus( rpCoeffCorrsSubdiag,
                                                  nCorrSubdiagRp );
        if ( bpErrStatus == Status.BAD || bpCorrStatus == Status.BAD ||
             rpErrStatus == Status.BAD || rpCorrStatus == Status.BAD ) {
            return null;
        }
        boolean hasBp = bpErrStatus == Status.PRESENT &&
                        bpCorrStatus == Status.PRESENT;
        boolean hasRp = rpErrStatus == Status.PRESENT &&
                        rpCorrStatus == Status.PRESENT;
        if ( ! ( hasBp || hasRp ) ) {
            return null;
        }

        /* Prepare square covariance matrices from subdiagonal correlation
         * matrices, then resample coefficient to wavelength basis
         * and retrieve the leading diagonal to get errors in the new basis -
         * Montegriffo et al. eq (37). */
        final double[] bpFluxVariances;
        if ( hasBp ) {
            double[][] bpCoeffCovars =
                toCovariance( bpNbase_, bpCoeffCorrsSubdiag, bpCoeffErrs );
            bpFluxVariances =
                congruenceLeadingDiagonal( bpMatrix_, bpCoeffCovars, bpNb );
        }
        else {
            bpFluxVariances = null;
        }
        final double[] rpFluxVariances;
        if ( hasRp ) {
            double[][] rpCoeffCovars =
                toCovariance( rpNbase_, rpCoeffCorrsSubdiag, rpCoeffErrs );
            rpFluxVariances =
                congruenceLeadingDiagonal( rpMatrix_, rpCoeffCovars, rpNb );
        }
        else {
            rpFluxVariances = null;
        }

        /* Merge BP and RP errors in quadrature. */
        float[] fluxErrs = new float[ nSample_ ];
        for ( int is = 0; is < nSample_; is++ ) {
            double bpFactor = hasRp || bpMerge_[ is ] == 0 ? bpMerge_[ is ] : 1;
            double rpFactor = hasBp || rpMerge_[ is ] == 0 ? rpMerge_[ is ] : 1;
            double fluxVar = 0;
            boolean hasData = false;
            if ( hasBp && bpFactor != 0 ) {
                fluxVar += bpFluxVariances[ is ] * bpFactor * bpFactor;
                hasData = true;
            }
            if ( hasRp && rpFactor != 0 ) {
                fluxVar += rpFluxVariances[ is ] * rpFactor * rpFactor;
                hasData = true;
            }
            fluxErrs[ is ] = hasData ? (float) Math.sqrt( fluxVar )
                                     : Float.NaN;
        }
        return fluxErrs;
    }

    /**
     * Prepares a square symmetric covariance matrix from a
     * subdiagonal correlation matrix and associated errors.
     *
     * @param  n   linear dimension of matrix
     * @param  corrsSubdiag  (n*(n-1)/2)-element vector giving subdiagonal
     *                       elements of the correlation matrix
     *                       (1-element row, 2-element row, 3-element row, ...)
     * @param  errs   n-element array giving errors
     * @return  n*n covariance matrix
     */
    private static double[][] toCovariance( int n, float[] corrsSubdiag,
                                            float[] errs ) {
        double[][] covars = new double[ n ][ n ];
        int k = 0;
        for ( int i = 1; i < n; i++ ) {
            for ( int j = 0; j < i; j++ ) {
                double d = corrsSubdiag[ k++ ] * errs[ i ] * errs[ j ];
                covars[ j ][ i ] = d;
                covars[ i ][ j ] = d;
            }
        }
        for ( int i = 0; i < n; i++ ) {
            covars[ i ][ i ] = 1.0 * errs[ i ] * errs[ i ];
        }
        return covars;
    }

    /**
     * Behaves as if performing the congruence transformation
     * A * B * A^T for a square matrix B, and then returning the
     * leading diagonal of the result.  Truncation may be applied.
     *
     * <p>If any element of the first supplied array is null,
     * it is assumed equivalent to a row of zeros.
     *
     * @param   a  n*m matrix A, may contain nulls to indicate a row of zeros
     * @param   b  n*n matrix B
     * @param   n1  subdimension of n to use;
     *              elements &gt;=n1 will be treated as if zero
     * @return  m-element vector giving leading diagonal of A*B*A^T
     */
    private static double[] congruenceLeadingDiagonal( double[][] a,
                                                       double[][] b,
                                                       int n1 ) {
        int m = a.length;
        int n = b.length;
        double[][] left = new double[ m ][ n1 ];
        for ( int i = 0; i < m; i++ ) {
            if ( a[ i ] != null ) {
                for ( int j = 0; j < n1 ; j++ ) {
                    for ( int k = 0; k < n1; k++ ) {
                        left[ i ][ j ] += a[ i ][ k ] * b[ k ][ j ];
                    }
                }
            }
        }
        double[] diag = new double[ m ];
        for ( int ij = 0; ij < m; ij++ ) {
            if ( a[ ij ] != null ) {
                for ( int k = 0; k < n1; k++ ) {
                    diag[ ij ] += left[ ij ][ k ] * a[ ij ][ k ];
                }
            }
        }
        return diag;
    }

    /**
     * Returns a BufferedReader to read from a given URL.
     *
     * @param  url  URL
     * @return  buffered reader
     */
    private static BufferedReader openStream( URL url )
            throws IOException {
        return new BufferedReader(
                       new InputStreamReader( url.openStream(),
                                              StandardCharsets.UTF_8 ) );
    }

    /**
     * Reads a fixed number of double values from a comma-separated string.
     *
     * @param  line  input text
     * @param  n   required number of values to read
     * @return   n-element array of values read
     * @throws  IllegalArgumentException  if wrong number of fields
     * @throws  NumberParseException  if they're not all numeric
     */
    private static double[] readDoubles( String line, int n ) {
        String[] fields = line.split( "," );
        if ( fields.length != n ) {
            throw new IllegalArgumentException( "Wrong number of fields: "
                                              + fields.length + " != " + n );
        }
        double[] values = new double[ n ];
        for ( int i = 0; i < n; i++ ) {
            values[ i ] = Double.parseDouble( fields[ i ] );
        }
        return values;
    }

    /**
     * Given an array, returns the input array if that array has any
     * non-zero elements, otherwise returns null.
     *
     * @param   array  input array
     * @return   null iff input is all zeros, input array otherwise
     */
    private static double[] zerosToNull( double[] array ) {
        return DoubleStream.of( array )
                           .allMatch( d -> d == 0.0 ) ? null : array;
    }

    /**
     * Returns an instance that doesn't work.
     *
     * @return  dummy instance
     */
    private static XpSpectrumSampler createDummySampler() {
        return new XpSpectrumSampler( 0, 0, new double[0], 0, 0,
                                      new double[0][0], new double[0][0],
                                      new double[0], new double[0] );
    }

    /**
     * Returns an instance for working with Gaia DR3 data.
     *
     * @return  Gaia DR3 instance
     */
    private static XpSpectrumSampler createDr3Sampler() {
        Class<?> clazz = XpSpectrumSampler.class;
        URL samplingUrl = clazz.getResource( "XpSampling_v375wiv142r.csv" );
        URL mergeUrl = clazz.getResource( "XpMerge_v375wiv142r.csv" );
        try {
            return createSampler( samplingUrl, mergeUrl );
        }
        catch ( IOException e ) {
            logger_.log( Level.SEVERE,
                         "Failed to load Gaia DR3 XP coefficients", e );
            return createDummySampler();
        }
    }

    /**
     * Returns an instance for working with Gaia DR4 data.
     *
     * @return  Gaia DR4 instance
     */
    private static XpSpectrumSampler createDr4Sampler() {
        Class<?> clazz = XpSpectrumSampler.class;
        URL samplingUrl = clazz.getResource( "XpSampling-dr4.csv" );
        URL mergeUrl = clazz.getResource( "XpMerge-dr4.csv" );
        try {
            return createSampler( samplingUrl, mergeUrl );
        }
        catch ( IOException e ) {
            logger_.log( Level.SEVERE,
                         "Failed to load Gaia DR4 XP coefficients", e );
            return createDummySampler();
        }
    }

    /**
     * Returns a sampler instance based on XpSampling and XpMerge files
     * in the format supplied by Gaia DR3 Auxiliary Data.
     *
     * @param  samplingUrl  URL for XpSampling file
     * @param  mergeUrl    URL for XpMerge file
     * @return   XpSpectrumSampler instance
     * @throws  IOException  if the the resources are missing or broken
     */
    public static XpSpectrumSampler createSampler( URL samplingUrl,
                                                   URL mergeUrl )
            throws IOException {
        final long solutionId;
        final int nSample;
        final int bpNbase;
        final int rpNbase;
        final double[][] bpMatrix;
        final double[][] rpMatrix;
        try ( BufferedReader sIn = openStream( samplingUrl ) ) {
            String[] fields0 = sIn.readLine().split( "," );
            if ( fields0.length != 4 ) {
                throw new IllegalArgumentException( "Bad sampling header" );
            }
            solutionId = Long.parseLong( fields0[ 0 ] );
            nSample = Integer.parseInt( fields0[ 1 ] );
            bpNbase = Integer.parseInt( fields0[ 2 ] );
            rpNbase = Integer.parseInt( fields0[ 3 ] );
            bpMatrix = new double[ nSample ][];
            for ( int is = 0; is < nSample; is++ ) {
                bpMatrix[ is ] =
                   zerosToNull( readDoubles( sIn.readLine(), bpNbase ) );
            }
            rpMatrix = new double[ nSample ][];
            for ( int is = 0; is < nSample; is++ ) {
                rpMatrix[ is ] =
                    zerosToNull( readDoubles( sIn.readLine(), rpNbase ) );
            }
        }
        catch ( RuntimeException e ) {
            throw new IOException( "Format error in XpSampling file "
                                 + samplingUrl, e );
        }
        final double[] wavelengths;
        final double[] bpMerge;
        final double[] rpMerge;
        try ( BufferedReader mIn = openStream( mergeUrl ) ) {
            String[] fields0 = mIn.readLine().split( "," );
            if ( fields0.length != 2 ) {
                throw new IllegalArgumentException( "Bad merge header" );
            }
            if ( Long.parseLong( fields0[ 0 ] ) != solutionId ) {
                throw new IllegalArgumentException( "Solution ID mismatch" );
            }
            if ( Integer.parseInt( fields0[ 1 ] ) != nSample ) {
                throw new IllegalArgumentException( "Sample count mismatch" );
            }
            wavelengths = readDoubles( mIn.readLine(), nSample );
            bpMerge = readDoubles( mIn.readLine(), nSample );
            rpMerge = readDoubles( mIn.readLine(), nSample );
        }
        catch ( RuntimeException e ) {
            throw new IOException( "Format error in XpMerge file "
                                 + mergeUrl, e );
        }
        return new XpSpectrumSampler( solutionId, nSample, wavelengths,
                                      bpNbase, rpNbase, bpMatrix, rpMatrix,
                                      bpMerge, rpMerge );
    }

    /**
     * Returns a usable base count based on a user-supplied value and
     * the fixed number of bases defined by the model.
     * If the user-supplied value is less than zero, the model-fixed value
     * is used, otherwise the user-supplied value is clipped to the
     * range 0..modelNbase.
     * 
     * @param   userNbase    user-supplied basis count,
     *                       or -1 for model-defined value
     * @param   modelNbase   model-defined basis count
     * @return   adjusted basis count in range 0..modelNbase
     */
    private static int limitNbase( int userNbase, int modelNbase ) {
        return userNbase >= 0 && userNbase <= modelNbase
             ? userNbase
             : modelNbase;
    }

    /**
     * Indicates the status of input array data.
     */
    private enum Status {

        /** Apparently genuine data. */
        PRESENT,

        /** Apparently a placeholder indicating missing data. */
        ABSENT,

        /** Apparently garbage in. */
        BAD;

        /**
         * Returns the status of a double array with a given required length.
         *
         * @param  array  input array
         * @param  n      expected length of input array
         * @return  data status of input array
         */
        public static Status arrayStatus( double[] array, int n ) {
            if ( array == null || array.length == 0 ) {
                return Status.ABSENT;
            }
            else if ( array.length != n ) {
                return Status.BAD;
            }
            else if ( array[ 0 ] == 0 ) {
                for ( int i = 1; i < n; i++ ) {
                    if ( array[ i ] != 0 ) {
                        return Status.PRESENT;
                    }
                }
                return Status.ABSENT;  // array is all zeros
            }
            else if ( Double.isNaN( array[ 0 ] ) ) {
                for ( int i = 1; i < n; i++ ) {
                    if ( ! Double.isNaN( array[ i ] ) ) {
                        return Status.PRESENT;
                    }
                }
                return Status.ABSENT;  // array is all NaNs
            }
            else {
                return Status.PRESENT;
            }
        }

        /**
         * Returns the status of a float array with a given required length.
         *
         * @param  array  input array
         * @param  n      expected length of input array
         * @return  data status of input array
         */
        public static Status arrayStatus( float[] array, int n ) {
            if ( array == null || array.length == 0 ) {
                return Status.ABSENT;
            }
            else if ( array.length != n ) {
                return Status.BAD;
            }
            else if ( array[ 0 ] == 0 ) {
                for ( int i = 1; i < n; i++ ) {
                    if ( array[ i ] != 0 ) {
                        return Status.PRESENT;
                    }
                }
                return Status.ABSENT;  // array is all zeros
            }
            else if ( Float.isNaN( array[ 0 ] ) ) {
                for ( int i = 1; i < n; i++ ) {
                    if ( ! Float.isNaN( array[ i ] ) ) {
                        return Status.PRESENT;
                    }
                }
                return Status.ABSENT;  // array is all NaNs
            }
            else {
                return Status.PRESENT;
            }
        }
    }
}

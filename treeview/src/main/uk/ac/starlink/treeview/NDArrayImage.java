package uk.ac.starlink.treeview;

import java.awt.image.BufferedImage;
import java.awt.image.IndexColorModel;
import java.awt.image.WritableRaster;
import java.io.IOException;
import java.util.Arrays;
import uk.ac.starlink.array.AccessMode;
import uk.ac.starlink.array.ArrayAccess;
import uk.ac.starlink.array.NDArray;
import uk.ac.starlink.array.NDArrays;
import uk.ac.starlink.array.NDShape;
import uk.ac.starlink.array.Requirements;
import uk.ac.starlink.array.Type;
import uk.ac.starlink.ttools.plot.Shader;
import uk.ac.starlink.ttools.plot.Shaders;

/**
 * Renders a 2-dimensional NDArray as a coloured image.
 * The colour map levels run linearly between cut levels which enclose
 * the central 98% of the pixel values, and bad pixels are transparent.
 * The first pixel of the array is drawn at the bottom left of the image,
 * so that the Y axis points up as it does in the array's pixel
 * coordinates.
 *
 * @author   Mark Taylor
 * @author   Claude
 */
public class NDArrayImage {

    /** Percentage of pixel values that lie between the cut levels. */
    public static final double CUT_PERCENT = 98.0;

    /** Maximum number of pixel values used to work out the cut levels. */
    private static final int MAX_SAMPLE = 1000000;

    private static final IndexColorModel COLOR_MODEL =
        createColorModel( Shaders.LUT_HEAT );

    /**
     * Private constructor prevents instantiation.
     */
    private NDArrayImage() {
    }

    /**
     * Reads a 2-dimensional NDArray and returns an image of its pixels.
     *
     * @param  nda  2-dimensional NDArray
     * @return  image with one pixel for each array element
     * @throws  IOException  if there is an error reading the data
     * @throws  IllegalArgumentException  if the array is not 2-dimensional
     *          or is too large to draw
     */
    public static BufferedImage createImage( NDArray nda ) throws IOException {
        NDShape shape = nda.getShape();
        if ( shape.getNumDims() != 2 ) {
            throw new IllegalArgumentException( "NDArray " + nda
                                              + " not 2-d" );
        }
        long[] dims = shape.getDims();
        long npix = dims[ 0 ] * dims[ 1 ];
        if ( npix > Integer.MAX_VALUE ) {
            throw new IllegalArgumentException( "Array too large to display ("
                                              + dims[ 0 ] + "x" + dims[ 1 ]
                                              + ")" );
        }
        int width = (int) dims[ 0 ];
        int height = (int) dims[ 1 ];
        float[] data = readData( nda, (int) npix );
        double[] cuts = getCutLevels( data );
        return createImage( data, width, height, cuts[ 0 ], cuts[ 1 ] );
    }

    /**
     * Reads all the pixel values of an array as floats,
     * with bad values as NaN.
     *
     * @param  nda  array
     * @param  npix  number of pixels in the array
     * @return  pixel values in array order
     */
    private static float[] readData( NDArray nda, int npix )
            throws IOException {
        Requirements req = new Requirements( AccessMode.READ )
                          .setType( Type.FLOAT )
                          .setBadValue( Float.valueOf( Float.NaN ) );
        NDArray fnda = NDArrays.toRequiredArray( nda, req );
        float[] data = new float[ npix ];
        ArrayAccess acc = fnda.getAccess();
        try {
            acc.read( data, 0, npix );
        }
        finally {
            acc.close();
        }
        return data;
    }

    /**
     * Works out cut levels enclosing the central {@link #CUT_PERCENT}
     * of the finite values in an array, from a sample of at most
     * {@link #MAX_SAMPLE} of them.
     * If that range is empty, it is widened so that the lower cut is
     * less than the upper.
     *
     * @param  data  pixel values, bad ones NaN
     * @return  2-element array (low cut, high cut)
     */
    static double[] getCutLevels( float[] data ) {
        int step = Math.max( 1, data.length / MAX_SAMPLE );
        float[] sample = new float[ ( data.length + step - 1 ) / step ];
        int ns = 0;
        for ( int i = 0; i < data.length; i += step ) {
            float v = data[ i ];
            if ( ! Float.isNaN( v ) && ! Float.isInfinite( v ) ) {
                sample[ ns++ ] = v;
            }
        }
        if ( ns == 0 ) {
            return new double[] { 0.0, 1.0 };
        }
        Arrays.sort( sample, 0, ns );
        double frac = 0.5 * ( 1.0 - 0.01 * CUT_PERCENT );
        int ilo = (int) Math.floor( frac * ( ns - 1 ) );
        int ihi = (int) Math.ceil( ( 1.0 - frac ) * ( ns - 1 ) );
        double lo = sample[ ilo ];
        double hi = sample[ ihi ];
        if ( ! ( lo < hi ) ) {
            lo = sample[ 0 ];
            hi = sample[ ns - 1 ];
        }
        if ( ! ( lo < hi ) ) {
            lo = lo - 0.5;
            hi = hi + 0.5;
        }
        return new double[] { lo, hi };
    }

    /**
     * Makes an image from pixel values and cut levels.
     *
     * @param  data  pixel values in array order, bad ones NaN
     * @param  width  number of pixels along the first axis
     * @param  height  number of pixels along the second axis
     * @param  lo  value drawn black
     * @param  hi  value drawn white
     * @return  image
     */
    static BufferedImage createImage( float[] data, int width, int height,
                                      double lo, double hi ) {
        BufferedImage image =
            new BufferedImage( width, height, BufferedImage.TYPE_BYTE_INDEXED,
                               COLOR_MODEL );
        WritableRaster raster = image.getRaster();
        byte[] row = new byte[ width ];
        double scale = 254.0 / ( hi - lo );
        for ( int iy = 0; iy < height; iy++ ) {
            int base = iy * width;
            for ( int ix = 0; ix < width; ix++ ) {
                float v = data[ base + ix ];
                int index;
                if ( Float.isNaN( v ) ) {
                    index = 0;
                }
                else if ( v <= lo ) {
                    index = 1;
                }
                else if ( v >= hi ) {
                    index = 255;
                }
                else {
                    index = 1 + (int) Math.round( ( v - lo ) * scale );
                }
                row[ ix ] = (byte) index;
            }
            raster.setDataElements( 0, height - 1 - iy, width, 1, row );
        }
        return image;
    }

    /**
     * Returns a colour model with a transparent entry at index 0
     * and a black to white ramp in indices 1 to 255.
     *
     * @return  colour model
     */
    private static IndexColorModel createGreyModel() {
        byte[] grey = new byte[ 256 ];
        for ( int i = 1; i < 256; i++ ) {
            grey[ i ] = (byte) Math.round( ( i - 1 ) * 255.0 / 254.0 );
        }
        return new IndexColorModel( 8, 256, grey, grey, grey, 0 );
    }

    /**
     * Returns a colour model with a transparent entry at index 0
     * and a coloured ramp in indices 1 to 255.
     *
     * @param   shader   colour map definition
     * @return  colour model
     */
    private static IndexColorModel createColorModel( Shader shader ) {
        byte[] grey = new byte[ 256 ];
        byte[] r = new byte[ 256 ];
        byte[] g = new byte[ 256 ];
        byte[] b = new byte[ 256 ];
        for ( int i = 1; i < 256; i++ ) {
            float[] rgba = new float[ 4 ];
            shader.adjustRgba( rgba, ( i - 1 ) / 255f );
            r[ i ] = (byte) ( rgba[ 0 ] * 255 );
            g[ i ] = (byte) ( rgba[ 1 ] * 255 );
            b[ i ] = (byte) ( rgba[ 2 ] * 255 );
        }
        return new IndexColorModel( 8, 256, r, g, b, 0 );
    }
}

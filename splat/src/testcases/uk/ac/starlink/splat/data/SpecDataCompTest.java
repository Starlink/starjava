package uk.ac.starlink.splat.data;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import uk.ac.starlink.ast.Frame;
import uk.ac.starlink.ast.FrameSet;
import uk.ac.starlink.ast.SpecFrame;
import uk.ac.starlink.ast.WinMap;
import uk.ac.starlink.splat.util.SplatException;
import uk.ac.starlink.util.TestCase;

/**
 * Tests how a SpecDataComp aligns its spectra. The same spectrum can be in
 * several plots, each with a SpecDataComp of its own, and plots are updated
 * by the event thread, by the thread that loads spectra and by those that
 * highlight the current spectrum.
 */
public class SpecDataCompTest
    extends TestCase
{
    private static final int NTHREAD = 4;
    private static final int NROUND = 2000;

    /** The limits of both spectra in the coordinates of the first. */
    private static final double[] RANGE = { 345.0, 346.5, 1.0, 5.0 };

    /** 345 to 346 GHz, with values from 1 to 3 V. */
    private SpecData ghz;

    /** 345500 to 346500 MHz, with values from 2000 to 5000 mV. */
    private SpecData mhz;

    public SpecDataCompTest( String name )
    {
        super( name );
    }

    protected void setUp()
        throws SplatException
    {
        ghz = spectrum( "GHz", 345.0, 346.0, "V",
                        new double[] { 1.0, 3.0, 2.0 } );
        mhz = spectrum( "MHz", 345500.0, 346500.0, "mV",
                        new double[] { 2000.0, 5000.0, 3000.0 } );
    }

    public void testRange()
        throws SplatException
    {
        checkRange( plot().getAutoRange() );
    }

    /**
     * Alignment is a matter for one plot, so it leaves the coordinates of
     * the spectra as they were, attributes that it uses itself included.
     */
    public void testSpectraAreUnchanged()
        throws SplatException
    {
        ghz.getAst().getRef().set( "AlignSystem(1)=VRAD" );
        mhz.getAst().getRef().set( "AlignSystem(1)=VOPT" );
        String ghzBefore = currentFrame( ghz ).toString();
        String mhzBefore = currentFrame( mhz ).toString();
        checkRange( plot().getAutoRange() );
        assertEquals( ghzBefore, currentFrame( ghz ).toString() );
        assertEquals( mhzBefore, currentFrame( mhz ).toString() );
    }

    /** Several plots showing the same spectra, each updated by a thread. */
    public void testPlotsSharingSpectra()
        throws Exception
    {
        List<SpecDataComp> plots = new ArrayList<SpecDataComp>();
        for ( int i = 0; i < NTHREAD; i++ ) {
            plots.add( plot() );
        }
        update( plots );
    }

    /**
     * Aligns the spectra of each plot many times, all plots at once with a
     * thread for each, and checks the limits found every time.
     */
    private void update( List<SpecDataComp> plots )
        throws Exception
    {
        ExecutorService threads = Executors.newFixedThreadPool( plots.size() );
        try {
            final CountDownLatch start = new CountDownLatch( plots.size() );
            List<Future<Void>> results = new ArrayList<Future<Void>>();
            for ( final SpecDataComp plot : plots ) {
                results.add( threads.submit( new Callable<Void>() {
                    public Void call()
                        throws Exception
                    {
                        start.countDown();
                        start.await();
                        for ( int i = 0; i < NROUND; i++ ) {
                            plot.regenerate();
                            checkRange( plot.getAutoRange() );
                        }
                        return null;
                    }
                } ) );
            }
            for ( Future<Void> result : results ) {
                result.get();
            }
        }
        finally {
            threads.shutdownNow();
        }
    }

    /** A plot's spectra, matched in coordinates and in data units. */
    private SpecDataComp plot()
        throws SplatException
    {
        SpecDataComp plot = new SpecDataComp( ghz );
        plot.setCoordinateMatching( true );
        plot.setDataUnitsMatching( true );
        plot.add( mhz );
        return plot;
    }

    private void checkRange( double[] range )
    {
        assertArrayEquals( RANGE, range, 1.0E-6 );
    }

    private static Frame currentFrame( SpecData spectrum )
    {
        return spectrum.getAst().getRef().getFrame( FrameSet.AST__CURRENT );
    }

    /**
     * A spectrum whose frequencies run linearly between two values and whose
     * data units are not those of a flux.
     */
    private static SpecData spectrum( String unit, double first, double last,
                                      String dataUnits, double[] data )
        throws SplatException
    {
        SpecFrame frame = new SpecFrame();
        frame.set( "System=FREQ,StdOfRest=Helio,RestFreq=345.8 GHz" );
        frame.set( "Unit=" + unit );
        FrameSet frameSet = new FrameSet( new Frame( 1 ) );
        frameSet.addFrame( FrameSet.AST__BASE,
                           new WinMap( 1, new double[] { 1.0 },
                                       new double[] { data.length },
                                       new double[] { first },
                                       new double[] { last } ),
                           frame );
        MEMSpecDataImpl impl = new MEMSpecDataImpl( unit );
        impl.setFullData( frameSet, dataUnits, data );
        return new SpecData( impl );
    }
}

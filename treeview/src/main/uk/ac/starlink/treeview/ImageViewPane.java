package uk.ac.starlink.treeview;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.concurrent.ExecutionException;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.SwingWorker;
import uk.ac.starlink.array.NDArray;
import uk.ac.starlink.ast.FrameSet;
import uk.ac.starlink.ast.Plot;

/**
 * This is the business end of an ImageViewer - it displays
 * an image in an unadorned window, and generates a corresponding
 * Plot object if WCS info is supplied.
 * <p>
 * You can choose whether the image is calculated asynchronously or not.
 * If so, the pixels are read and the image is made in a background
 * thread, and a message is shown in its place until it is ready.
 * If not, the GUI can hang while the image is calculated.
 * In general you should go for async updates if the calculation time
 * may be long.
 *
 * @author   Mark Taylor (Starlink)
 */
public class ImageViewPane extends JPanel {

    private Plot plot;
    private JPanel plotPanel;
    private boolean doPlot = true;

    private static final Logger logger_ =
        Logger.getLogger( "uk.ac.starlink.treeview" );

    /**
     * Construct an image view from an NDArray.
     *
     * @param  nda   a 2-dimensional readable NDArray with random access.
     * @param  wcs     an AST frameset containing coordinate information.
     *                 May be null
     * @param  async   true if the image may be calculated asynchronously
     * @throws  IOException  if there is an error in data access
     */
    public ImageViewPane( final NDArray nda, FrameSet wcs,
                          boolean async ) throws IOException {
        long[] dims = nda.getShape().getDims();
        int width = (int) dims[ 0 ];
        int height = (int) dims[ 1 ];
        final ImagePanel disp = new ImagePanel();
        disp.setPreferredSize( new Dimension( width, height ) );

        /* Arrange coordinate plotting if necessary. */
        JComponent mainPanel;
        if ( wcs != null ) {

            /* Create a Plot with enough space round it to do axis labelling. */
            int lgap = 70;
            int rgap = 20;
            int tgap = 40;
            int bgap = 50;
            Dimension holdersize =
                new Dimension( width + lgap + rgap, height + tgap + bgap );
            Rectangle outRect = new Rectangle( holdersize );
            Rectangle inRect = new Rectangle( lgap, tgap, width, height );
            double[] basebox = new double[ 4 ];
            basebox[ 0 ] = 0.5;
            basebox[ 1 ] = 0.5;
            basebox[ 2 ] = 0.5 + width;
            basebox[ 3 ] = 0.5 + height;
            plot = new Plot( wcs, outRect, basebox, lgap, rgap, bgap, tgap );

            /* Configure the Plot. */
            plot.setGrid( true );
            plot.setColour( "grid", 0x8000ff00 );
            plot.setColour( "ticks", Color.GREEN.getRGB() );
            plot.setColour( "textlab", Color.BLACK.getRGB() );
            plot.grid();

            /* Make a panel which will cope with redrawing it as required. */
            plotPanel = new JPanel() {
                protected void paintComponent( Graphics g ) {
                    super.paintComponent( g );
                    plot.paint( g );
                }
            };
            plotPanel.setOpaque( false );

            /* Put both the image display and the plot panel into a new
             * container which has no LayoutManager, doing placement manually
             * so they line up properly, with the plot on top. */
            JPanel holder = new JPanel();
            holder.setOpaque( false );
            holder.setLayout( null );
            holder.setPreferredSize( holdersize );
            holder.add( plotPanel );
            holder.add( disp );
            plotPanel.setBounds( outRect );
            disp.setBounds( inRect );
            mainPanel = holder;
        }

        /* No coordinates - just put the image into this panel. */
        else {
            disp.setBorder( BorderFactory.createLineBorder( Color.BLACK, 1 ) );
            mainPanel = disp;
        }
        add( mainPanel );

        /* Make the image, now or in the background. */
        if ( async ) {
            disp.setMessage( "Reading image..." );
            new SwingWorker<BufferedImage,Void>() {
                protected BufferedImage doInBackground() throws IOException {
                    return NDArrayImage.createImage( nda );
                }
                protected void done() {
                    try {
                        disp.setImage( get() );
                    }
                    catch ( InterruptedException e ) {
                        disp.setMessage( "Interrupted" );
                    }
                    catch ( ExecutionException e ) {
                        Throwable err = e.getCause();
                        logger_.log( Level.WARNING,
                                     "Failed to make image", err );
                        disp.setMessage( "Failed to make image: " + err );
                    }
                }
            }.execute();
        }
        else {
            disp.setImage( NDArrayImage.createImage( nda ) );
        }
    }

    /**
     * Returns the Plot object which is used to plot a grid over the
     * image.  May be null if no WCS was supplied.
     *
     * @return plot the plot
     */
    public Plot getPlot() {
        return plot;
    }

    /**
     * Determines whether the plot graphics will actually be written over
     * the image at the next rePlot call.
     *
     * @param  doPlot  whether to draw anything
     */
    public void setDoPlot( boolean doPlot ) {
        this.doPlot = doPlot;
    }

    /**
     * Redraws the Plot object, taking into account any reconfiguration that
     * has been done on it.
     */
    public void rePlot() {
        plot.clear();
        if ( doPlot ) {
            plot.grid();
        }
        plotPanel.repaint();
    }

    /**
     * Component which paints an image at its natural size,
     * or a message while there is no image.
     */
    private static class ImagePanel extends JComponent {
        private BufferedImage image_;
        private String message_;

        /**
         * Sets the image to paint.
         *
         * @param  image  image
         */
        void setImage( BufferedImage image ) {
            image_ = image;
            message_ = null;
            repaint();
        }

        /**
         * Sets a message to show in place of the image.
         *
         * @param  message  message text
         */
        void setMessage( String message ) {
            image_ = null;
            message_ = message;
            repaint();
        }

        @Override
        protected void paintComponent( Graphics g ) {
            super.paintComponent( g );
            if ( image_ != null ) {
                g.drawImage( image_, 0, 0, null );
            }
            else if ( message_ != null ) {
                g.setColor( getForeground() );
                g.drawString( message_, 10,
                              10 + g.getFontMetrics().getAscent() );
            }
        }
    }
}

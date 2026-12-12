package uk.ac.starlink.splat.iface;

import java.awt.BorderLayout;

import javax.swing.BorderFactory;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

/**
 * A progress bar and a text field together in a panel, showing the
 * status of a background operation, such as a download.
 * The progress bar is on the left, the text on the right.
 *
 * @see ProgressPanel
 */
public class StatusPanel
    extends JPanel
{
    /** Shows progress, or animates while the amount done is unknown. */
    protected JProgressBar progressBar;

    /** Shows status messages. */
    protected JTextField textField;

    /**
     * Create the panel. Must be called on the event dispatching thread.
     */
    public StatusPanel()
    {
        setLayout( new BorderLayout() );

        progressBar = new JProgressBar();
        progressBar.setStringPainted( false );
        progressBar.setToolTipText( "Download progress" );
        progressBar.setBorder( BorderFactory.createLoweredBevelBorder() );
        add( progressBar, BorderLayout.WEST );

        textField = new JTextField( 0 );
        textField.setEditable( false );
        textField.setToolTipText( "Progress messages" );
        textField.setBackground( getBackground() );
        textField.setBorder( BorderFactory.createLoweredBevelBorder() );
        add( textField, BorderLayout.CENTER );
    }

    /**
     * Return the text field that shows the status messages.
     */
    public JTextField getTextField()
    {
        return textField;
    }

    /**
     * Return the progress bar.
     */
    public JProgressBar getProgressBar()
    {
        return progressBar;
    }

    /**
     * Set the status text. This method may be called from any thread.
     */
    public void setText( final String s )
    {
        if ( !SwingUtilities.isEventDispatchThread() ) {
            SwingUtilities.invokeLater( new Runnable()
                {
                    public void run()
                    {
                        textField.setText( s );
                    }
                });
            return;
        }
        textField.setText( s );
    }

    /**
     * Set the percent done, ending any animation. A value of zero or less
     * resets the bar and hides the percent value. This method may be called
     * from any thread.
     */
    public void setProgress( final int percent )
    {
        if ( !SwingUtilities.isEventDispatchThread() ) {
            SwingUtilities.invokeLater( new Runnable()
                {
                    public void run()
                    {
                        setProgress( percent );
                    }
                });
            return;
        }
        progressBar.setIndeterminate( false );
        progressBar.setValue( percent );
        progressBar.setStringPainted( percent > 0 );
    }

    /**
     * Animate the progress bar to show that work of unknown extent is in
     * progress. Must be called on the event dispatching thread.
     */
    public void startAnimation()
    {
        progressBar.setStringPainted( false );
        progressBar.setIndeterminate( true );
    }

    /**
     * Stop the animation and reset the bar. Must be called on the event
     * dispatching thread.
     */
    public void stopAnimation()
    {
        progressBar.setIndeterminate( false );
        progressBar.setValue( 0 );
    }
}

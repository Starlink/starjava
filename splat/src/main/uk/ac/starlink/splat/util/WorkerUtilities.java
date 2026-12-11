package uk.ac.starlink.splat.util;

import java.util.concurrent.ExecutionException;

import javax.swing.SwingWorker;

/**
 * Static methods for running the {@link SwingWorker}s that query
 * services in the background.
 */
public class WorkerUtilities
{
    /**
     * Class of static methods, so no public constructor.
     */
    private WorkerUtilities()
    {
        //  Do nothing.
    }

    /**
     * Start a worker on a new thread of its own.
     * <p>
     * {@link SwingWorker#execute} runs workers on a shared pool of at most
     * ten threads, so a worker would wait for a free thread when more
     * services are queried at once, and workers that block waiting on other
     * workers (as the metadata queries do) could hold every thread of the
     * pool. A thread per worker runs every query at once and leaves the
     * pool free for other workers.
     *
     * @param worker the worker to run
     * @return the thread running the worker
     */
    public static Thread start( SwingWorker<?,?> worker )
    {
        Thread thread = new Thread( worker );
        thread.start();
        return thread;
    }

    /**
     * Return whether the background work of a worker that is done ended with
     * an exception, printing the exception's stack trace if it did.
     * A cancelled worker has not failed. Use this from
     * {@link SwingWorker#done}, which is called however the background
     * work ends, to skip the work that should follow only a background
     * computation that returned.
     *
     * @param worker a worker that is done
     * @return true if the worker's background work threw an exception
     */
    public static boolean failed( SwingWorker<?,?> worker )
    {
        if ( worker.isCancelled() ) {
            return false;
        }
        try {
            worker.get();
            return false;
        }
        catch (ExecutionException e) {
            e.getCause().printStackTrace();
            return true;
        }
        catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }
}

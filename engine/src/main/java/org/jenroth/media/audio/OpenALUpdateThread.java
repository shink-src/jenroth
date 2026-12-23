package org.jenroth.media.audio;

/**
 * Thread that calls a function in a loop until it's stopped.
 */
public class OpenALUpdateThread implements AutoCloseable {
    private volatile boolean bRunning = false;
    private Thread theThread = null;

    public void start(int interval, Runnable func) {
        if (bRunning)
            stop();
        bRunning = true;
        theThread = Thread.ofPlatform().daemon().name("OpenALUpdateThread").start(() -> {
            while (bRunning) {
                func.run();
                try {
                    Thread.sleep(interval);
                } catch (InterruptedException e) {
                    return;
                }
            }
        });
    }

    public void stop() {
        bRunning = false;
        if (theThread == null)
            return;

        boolean interrupted = false;
        while (true) {
            try {
                theThread.join();
                break;
            } catch (InterruptedException e) {
                interrupted = true;
            }
        }
        theThread = null;
        if (interrupted)
            Thread.currentThread().interrupt();
    }

    public boolean isRunning() {
        return bRunning && theThread != null;
    }

    @Override
    public void close() {
        stop();
    }
}

package searchengine.indexing.orchestration;

import java.util.concurrent.atomic.AtomicBoolean;

public final class StopSignal {

    private final AtomicBoolean stopRequested = new AtomicBoolean(false);

    public void requestStop() {
        stopRequested.set(true);
    }

    public boolean isStopRequested() {
        return stopRequested.get();
    }
}

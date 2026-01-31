package searchengine.indexing.crawl;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

public class PagesQueue {

    private final BlockingQueue<PageDto> queue;
    private final AtomicBoolean closed = new AtomicBoolean(false);

    public PagesQueue(int capacity) {
        this.queue = new LinkedBlockingQueue<>(capacity);
    }

    public void put(PageDto pageDto) throws InterruptedException {
        if (pageDto == null || closed.get()) {
            return;
        }
        queue.put(pageDto);
    }

    public PageDto poll(long timeoutMs) throws InterruptedException {
        return queue.poll(timeoutMs, TimeUnit.MILLISECONDS);
    }

    public void close() {
        closed.set(true);
    }

    public boolean isClosed() {
        return closed.get();
    }

    public boolean isEmpty() {
        return queue.isEmpty();
    }
}

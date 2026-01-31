package searchengine.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "indexing")
@Getter
@Setter
public class IndexingConfig {

    private String userAgent;
    private int maxPages;
    private int minDelayMs;
    private int maxDelayMs;
    private int timeoutMs;
    private int parallelism;
    private int crawlerParallelism;
    private int queueCapacity;
    private int batchSize;
    private long writerMaxWaitMs;
    private int maxDepth;
}


    package searchengine.indexing.http;

    import lombok.RequiredArgsConstructor;
    import lombok.extern.slf4j.Slf4j;
    import org.jsoup.Connection;
    import org.jsoup.Jsoup;
    import org.springframework.stereotype.Component;
    import searchengine.config.IndexingConfig;

    import java.io.IOException;

    @Slf4j
    @Component
    @RequiredArgsConstructor
    public class JsoupClient {

        private final IndexingConfig indexingConfig;

        public Connection.Response fetch(String url, String referrer) throws IOException {
            return Jsoup.connect(url)
                    .userAgent(indexingConfig.getUserAgent())
                    .timeout(indexingConfig.getTimeoutMs())
                    .followRedirects(true)
                    .ignoreHttpErrors(true)
                    .ignoreContentType(true)
                    .referrer(referrer)
                    .execute();
        }

    }

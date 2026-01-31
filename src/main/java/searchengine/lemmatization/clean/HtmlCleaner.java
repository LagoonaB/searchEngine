package searchengine.lemmatization.clean;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.springframework.stereotype.Component;

@Component("lemmaHtmlCleaner")
public class HtmlCleaner {

    public String cleanText(String html) {
        if (html == null || html.isBlank()) return "";

        Document doc = Jsoup.parse(html);
        doc.select("script, style, noscript, iframe, meta").remove();

        return doc.text();
    }

}

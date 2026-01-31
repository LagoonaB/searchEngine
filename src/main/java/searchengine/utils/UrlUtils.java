package searchengine.utils;

import java.net.URI;
import java.util.Locale;
import java.util.Set;

public final class UrlUtils {

    private static final Set<String> SKIP_PROTOCOLS = Set.of(
            "mailto:", "tel:", "javascript:", "ftp:", "file:"
    );

    private static final Set<String> SKIP_EXTENSIONS = Set.of(
            ".png", ".jpg", ".jpeg", ".gif", ".webp", ".svg", ".bmp", ".ico", ".tiff", ".tif", ".heic", ".avif",
            ".mp4", ".avi", ".mov", ".wmv", ".flv", ".mkv", ".webm", ".mpeg", ".mpg", ".3gp",
            ".mp3", ".wav", ".ogg", ".flac", ".aac", ".m4a", ".wma", ".opus",
            ".zip", ".rar", ".7z", ".tar", ".gz", ".bz2", ".xz", ".lz", ".lzma", ".cab",
            ".pdf", ".doc", ".docx", ".xls", ".xlsx", ".xlsm", ".ppt", ".pptx", ".odt", ".ods", ".odp", ".rtf", ".epub", ".txt",
            ".js", ".mjs", ".css", ".xml", ".xsl", ".xslt", ".json", ".rss", ".atom", ".yaml", ".yml",
            ".ttf", ".otf", ".woff", ".woff2", ".eot",
            ".dat", ".bin", ".exe", ".msi", ".dll", ".so", ".apk", ".ipa", ".iso", ".img", ".dmg",
            ".csv", ".log", ".tmp", ".bak", ".backup"
    );

    private UrlUtils() {
    }

    public static String canonicalSiteRoot(String rawUrl) {
        URI u = normalizeUri(safeUri(rawUrl));
        if (u == null) return null;
        return u.getScheme() + "://" + u.getHost();
    }

    public static String toInternalPath(String siteRoot, String baseUrl, String href) {
        String h = (href == null) ? "" : href.trim();
        if (h.isEmpty() || h.startsWith("#")) return null;
        if (shouldSkipByProtocol(h)) return null;

        URI site = normalizeUri(safeUri(siteRoot));
        if (site == null) return null;

        URI base = normalizeUri(safeUri(baseUrl));
        if (base == null) base = site;

        URI resolved;
        try {
            resolved = base.resolve(h);
        } catch (Exception e) {
            return null;
        }

        URI normalized = normalizeUri(resolved);
        return getString(site, normalized);
    }

    private static String getString(URI site, URI normalized) {
        if (normalized == null) return null;

        if (!isSameHost(site, normalized)) return null;

        String path = normalized.getPath();
        if (path == null || path.isBlank()) path = "/";

        return shouldSkipByExtension(path) ? null : path;
    }

    public static String normalizeAbsoluteUrl(String rawUrl) {
        URI u = normalizeUri(safeUri(rawUrl));
        return (u == null) ? null : u.toString();
    }

    public static String extractInternalPath(String siteRoot, String absoluteUrl) {
        URI site = normalizeUri(safeUri(siteRoot));
        if (site == null) return null;

        URI url = normalizeUri(safeUri(absoluteUrl));
        return getString(site, url);
    }

    private static boolean isSameHost(URI a, URI b) {
        return a.getHost().equals(b.getHost());
    }

    private static URI normalizeUri(URI u) {
        if (u == null) return null;

        String scheme = u.getScheme();
        String host = u.getHost();
        if (scheme == null || host == null) return null;

        scheme = scheme.toLowerCase(Locale.ROOT);
        if (!scheme.equals("http") && !scheme.equals("https")) return null;

        host = host.toLowerCase(Locale.ROOT);
        if (host.startsWith("www.")) host = host.substring(4);

        String path = u.getPath();
        if (path == null || path.isBlank()) path = "/";

        try {
            return new URI(scheme, null, host, -1, path, null, null);
        } catch (Exception e) {
            return null;
        }
    }

    private static URI safeUri(String s) {
        try {
            return (s == null) ? null : URI.create(s.trim());
        } catch (Exception e) {
            return null;
        }
    }

    private static boolean shouldSkipByProtocol(String href) {
        String lower = href.toLowerCase(Locale.ROOT);
        for (String p : SKIP_PROTOCOLS) {
            if (lower.startsWith(p)) return true;
        }
        return false;
    }

    private static boolean shouldSkipByExtension(String path) {
        String lower = path.toLowerCase(Locale.ROOT);
        for (String ext : SKIP_EXTENSIONS) {
            if (lower.endsWith(ext)) return true;
        }
        return false;
    }
}

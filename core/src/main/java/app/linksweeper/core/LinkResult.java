package app.linksweeper.core;

import java.util.List;

/** Outcome for one link found at [start, end) in the scanned text. */
public record LinkResult(int start, int end, String original, String cleaned, String host, String platform,
                         Status status, List<Removed> removed, List<String> keptIds) {
    public enum Status {
        /** Nothing to remove. */
        UNCHANGED,
        /** Tracking was removed locally. */
        CLEANED,
        /** A short link: only the platform's server knows where it leads. */
        SHORT_LINK
    }
}

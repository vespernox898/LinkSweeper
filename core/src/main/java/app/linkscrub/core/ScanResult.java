package app.linkscrub.core;

import java.util.List;

public record ScanResult(String text, List<LinkResult> links, Passphrase passphrase) {

    /** True when there is something worth telling the user. Plain text never is. */
    public boolean isInteresting() {
        if (links.isEmpty()) return passphrase != Passphrase.NONE;
        for (LinkResult l : links) if (l.status() != LinkResult.Status.UNCHANGED) return true;
        return false;
    }

    /** The original text with only the cleaned links swapped; every other character is untouched. */
    public String rewrittenText() {
        StringBuilder out = new StringBuilder();
        int at = 0;
        for (LinkResult l : links) {
            if (l.status() != LinkResult.Status.CLEANED) continue;
            out.append(text, at, l.start()).append(l.cleaned());
            at = l.end();
        }
        return out.append(text, at, text.length()).toString();
    }
}

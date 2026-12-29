package app.linksweeper.core;

import java.util.List;

public record ScanResult(String text, List<LinkResult> links, Passphrase passphrase) {

    /** True when there is something worth telling the user. Plain text never is. */
    public boolean isInteresting() {
        if (links.isEmpty()) return passphrase != Passphrase.NONE;
        for (LinkResult l : links) if (l.status() != LinkResult.Status.UNCHANGED) return true;
        return false;
    }

    /** Whether every link here may be cleaned without asking: chosen platforms only, and nothing left over to decide. */
    public boolean mayClean(java.util.Set<String> platforms) {
        boolean any = false;
        for (LinkResult l : links) {
            if (l.status() == LinkResult.Status.UNCHANGED) continue;
            if (l.status() != LinkResult.Status.CLEANED || !l.keptIds().isEmpty()) return false;
            if (!platforms.contains(l.platform() == null ? l.host() : l.platform())) return false;
            any = true;
        }
        return any && passphrase == Passphrase.NONE;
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

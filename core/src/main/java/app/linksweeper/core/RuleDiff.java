package app.linksweeper.core;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** What changed between two versions of a ClearURLs-format rule set, worked out on the device. */
public final class RuleDiff {
    private static final String[] LISTS = {"rules", "referralMarketing", "rawRules", "exceptions", "redirections"};

    /** One line of a rule set. type is the list it belongs to, for example "rules" or "exceptions". */
    public record Line(String type, String pattern) {
        /** The parameter name as a person would write it, without the regex wrapping. */
        public String readable() { return pattern.replace("(?:%3F)?", "").replaceAll("\\(\\?:", "(").replace("\\", ""); }
    }

    public record Change(String site, List<Line> added, List<Line> removed) { }

    private RuleDiff() { }

    public static List<Change> compare(String before, String after) throws JSONException {
        JSONObject a = before == null ? new JSONObject() : new JSONObject(before).getJSONObject("providers");
        JSONObject b = new JSONObject(after).getJSONObject("providers");
        Set<String> names = new TreeSet<>();
        for (java.util.Iterator<String> it = a.keys(); it.hasNext(); ) names.add(it.next());
        for (java.util.Iterator<String> it = b.keys(); it.hasNext(); ) names.add(it.next());
        List<Change> out = new ArrayList<>();
        for (String n : names) {
            Set<Line> old = lines(a.optJSONObject(n)), now = lines(b.optJSONObject(n));
            List<Line> added = new ArrayList<>(now), removed = new ArrayList<>(old);
            added.removeAll(old);
            removed.removeAll(now);
            if (!added.isEmpty() || !removed.isEmpty()) out.add(new Change(n, added, removed));
        }
        return out;
    }

    private static Set<Line> lines(JSONObject provider) throws JSONException {
        Set<Line> out = new LinkedHashSet<>();
        if (provider == null) return out;
        if (provider.has("urlPattern")) out.add(new Line("urlPattern", provider.getString("urlPattern")));
        for (String type : LISTS) {
            JSONArray l = provider.optJSONArray(type);
            if (l != null) for (int i = 0; i < l.length(); i++) out.add(new Line(type, l.getString(i)));
        }
        return out;
    }
}

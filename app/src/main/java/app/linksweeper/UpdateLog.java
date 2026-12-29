package app.linksweeper;

import app.linksweeper.core.RuleDiff;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** The last few rule updates, with every rule that was added or removed. */
final class UpdateLog {
    private static final int KEEP = 10;

    /** error is null on success. verified means the publisher's own SHA-256 matched. */
    record Result(String name, String url, String error, String sha, boolean verified, List<RuleDiff.Change> changes) { }

    record Run(long time, boolean auto, List<Result> results) {
        List<String> failed() {
            List<String> out = new ArrayList<>();
            for (Result r : results) if (r.error != null) out.add(r.name);
            return out;
        }
        boolean changed() {
            for (Result r : results) if (!r.changes.isEmpty()) return true;
            return false;
        }
    }

    private UpdateLog() { }

    static Result failed(String name, String url, Exception e) {
        String m = e.getMessage();
        return new Result(name, url, m == null || m.isBlank() ? e.getClass().getSimpleName() : m, "", false, List.of());
    }

    static void add(Store store, Run run) {
        List<Run> all = load(store);
        all.add(0, run);
        try {
            JSONArray a = new JSONArray();
            for (Run r : all.subList(0, Math.min(KEEP, all.size()))) {
                JSONArray rs = new JSONArray();
                for (Result x : r.results) {
                    JSONArray cs = new JSONArray();
                    for (RuleDiff.Change c : x.changes) cs.put(new JSONObject().put("s", c.site()).put("a", lines(c.added())).put("d", lines(c.removed())));
                    rs.put(new JSONObject().put("n", x.name).put("u", x.url).put("e", x.error == null ? JSONObject.NULL : x.error)
                            .put("h", x.sha).put("v", x.verified).put("c", cs));
                }
                a.put(new JSONObject().put("t", r.time).put("auto", r.auto).put("r", rs));
            }
            store.updateLog(a.toString());
            if (run.changed() || !run.failed().isEmpty()) store.updateSeen(false);
        } catch (Exception ignored) { /* the log is informational */ }
    }

    static List<Run> load(Store store) {
        List<Run> out = new ArrayList<>();
        String json = store.updateLog();
        if (json != null) try {
            JSONArray a = new JSONArray(json);
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.getJSONObject(i);
                List<Result> rs = new ArrayList<>();
                JSONArray ra = o.getJSONArray("r");
                for (int k = 0; k < ra.length(); k++) {
                    JSONObject x = ra.getJSONObject(k);
                    List<RuleDiff.Change> cs = new ArrayList<>();
                    JSONArray ca = x.getJSONArray("c");
                    for (int m = 0; m < ca.length(); m++) {
                        JSONObject c = ca.getJSONObject(m);
                        cs.add(new RuleDiff.Change(c.getString("s"), lines(c.getJSONArray("a")), lines(c.getJSONArray("d"))));
                    }
                    rs.add(new Result(x.getString("n"), x.getString("u"), x.isNull("e") ? null : x.getString("e"), x.getString("h"), x.getBoolean("v"), cs));
                }
                out.add(new Run(o.getLong("t"), o.getBoolean("auto"), rs));
            }
        } catch (JSONException ignored) { /* treated as empty */ }
        return out;
    }

    private static JSONArray lines(List<RuleDiff.Line> l) {
        JSONArray a = new JSONArray();
        for (RuleDiff.Line x : l) a.put(new JSONArray().put(x.type()).put(x.pattern()));
        return a;
    }

    private static List<RuleDiff.Line> lines(JSONArray a) throws JSONException {
        List<RuleDiff.Line> out = new ArrayList<>();
        for (int i = 0; i < a.length(); i++) out.add(new RuleDiff.Line(a.getJSONArray(i).getString(0), a.getJSONArray(i).getString(1)));
        return out;
    }
}

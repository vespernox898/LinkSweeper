package app.linksweeper.core;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * A character somebody drew: a zip with character.json and a few PNG strips. It holds pictures, a name and two
 * sentences for the home page, and nothing that could be run, fetched or shown in place of a warning or a button.
 * Entry names are only compared with the fixed list below and never used as paths.
 */
public record CharacterPack(String name, String by, int height, int fps, float mouthX, float mouthY, Map<String, Strip> strips, Map<String, Words> words) {
    public static final int FORMAT = 1, MOST_BYTES = 6_000_000, MOST_ENTRIES = 40, MOST_PIXELS = 1_000_000, MOST_FRAMES = 24;
    public static final String WALK = "walk", WORK = "work", REST = "rest", HANG = "hang";
    private static final List<String> STRIPS = List.of(WALK, WORK, REST, HANG);
    private static final String INFO = "character.json";

    /** Frames side by side in one picture, all of the same width. */
    public record Strip(int frames, int width, int height, byte[] png) { }

    /** What is said on the home page; done has {n} where the number goes. */
    public record Words(String none, String done) { }

    /** Why a file cannot be used, in words for the person who made it. */
    public static final class Unusable extends Exception {
        public Unusable(String why) { super(why); }
    }

    public static CharacterPack read(InputStream in) throws IOException, Unusable {
        Map<String, byte[]> files = new HashMap<>();
        int total = 0, entries = 0;
        try (ZipInputStream zip = new ZipInputStream(in)) {
            byte[] b = new byte[16384];
            for (ZipEntry e; (e = zip.getNextEntry()) != null; ) {
                if (++entries > MOST_ENTRIES) throw new Unusable("more than " + MOST_ENTRIES + " files");
                String key = known(e.getName());
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                for (int n; (n = zip.read(b)) > 0; ) { // counted while unpacking, whatever the zip claims
                    if ((total += n) > MOST_BYTES) throw new Unusable("larger than " + MOST_BYTES / 1_000_000 + " MB unpacked");
                    if (key != null) out.write(b, 0, n);
                }
                if (key != null && files.put(key, out.toByteArray()) != null) throw new Unusable(key + " is there twice");
            }
        } catch (java.util.zip.ZipException | IllegalArgumentException e) { throw new Unusable("not a readable zip"); }
        byte[] info = files.get(INFO);
        if (info == null) throw new Unusable(INFO + " is missing");
        if (info.length > 50_000) throw new Unusable(INFO + " is too large");
        try { return make(new JSONObject(new String(info, StandardCharsets.UTF_8)), files); }
        catch (JSONException e) { throw new Unusable(INFO + ": " + RuleShare.name(String.valueOf(e.getMessage()))); }
        catch (StackOverflowError e) { throw new Unusable(INFO + " is nested too deeply"); }
    }

    /** One folder around the files is fine, because many zip tools add it. */
    private static String known(String entry) {
        String[] parts = entry.split("/", -1);
        if (parts.length > 2) return null;
        String name = parts[parts.length - 1];
        if (name.equals(INFO)) return INFO;
        for (String s : STRIPS) if (name.equals(s + ".png")) return s;
        return null;
    }

    private static CharacterPack make(JSONObject o, Map<String, byte[]> files) throws JSONException, Unusable {
        int format = o.getInt("format");
        if (format > FORMAT) throw new Unusable("made for a newer version of the app");
        if (format != FORMAT) throw new Unusable("format must be " + FORMAT);
        String name = RuleShare.name(o.getString("name"));
        if (name.isEmpty()) throw new Unusable("name is empty");
        int height = within(o, "height", 100, 40, 140), fps = within(o, "fps", 8, 1, 24);
        JSONArray mouth = o.optJSONArray("mouth");
        float mx = mouth == null ? 40 : point(mouth, 0, -120, 120), my = mouth == null ? 10 : point(mouth, 1, 0, 140);
        JSONObject frames = o.optJSONObject("frames");
        Map<String, Strip> strips = new HashMap<>();
        for (String s : STRIPS) {
            byte[] png = files.get(s);
            if (png == null) continue;
            int n = frames == null ? 1 : within(frames, s, 1, 1, MOST_FRAMES);
            strips.put(s, strip(s, png, n));
        }
        if (!strips.containsKey(WALK)) throw new Unusable("walk.png is missing");
        Map<String, Words> words = new HashMap<>();
        JSONObject say = o.optJSONObject("say");
        if (say != null) for (Iterator<String> it = say.keys(); it.hasNext() && words.size() < 30; ) {
            String language = it.next();
            JSONObject w = say.optJSONObject(language);
            if (w == null) continue;
            String none = RuleShare.name(w.optString("none")), done = RuleShare.name(w.optString("done"));
            if (!done.contains("{n}")) done = "";
            words.put(language, new Words(none, done));
        }
        return new CharacterPack(name, RuleShare.name(o.optString("by")), height, fps, mx, my, Map.copyOf(strips), Map.copyOf(words));
    }

    /** The size is read from the header, so that a huge picture is refused before anything decodes it. */
    private static Strip strip(String name, byte[] b, int frames) throws Unusable {
        int[] head = {0x89, 'P', 'N', 'G', 13, 10, 26, 10, 0, 0, 0, 13, 'I', 'H', 'D', 'R'};
        if (b.length < 33) throw new Unusable(name + ".png is not a PNG");
        for (int i = 0; i < head.length; i++) if ((b[i] & 255) != head[i]) throw new Unusable(name + ".png is not a PNG");
        long w = number(b, 16), h = number(b, 20);
        if (w < 1 || h < 1 || w > 8192 || h > 2048 || w * h > MOST_PIXELS) throw new Unusable(name + ".png has more than " + MOST_PIXELS + " pixels");
        if (w % frames != 0) throw new Unusable(name + ".png: width " + w + " cannot be divided into " + frames + " frames");
        return new Strip(frames, (int) w, (int) h, b);
    }

    private static long number(byte[] b, int at) { return (b[at] & 255L) << 24 | (b[at + 1] & 255) << 16 | (b[at + 2] & 255) << 8 | b[at + 3] & 255; }

    private static int within(JSONObject o, String key, int normal, int least, int most) throws JSONException, Unusable {
        if (!o.has(key)) return normal;
        int v = o.getInt(key);
        if (v < least || v > most) throw new Unusable(key + " must be from " + least + " to " + most);
        return v;
    }

    private static float point(JSONArray a, int i, int least, int most) throws JSONException, Unusable {
        double v = a.getDouble(i);
        if (!(v >= least && v <= most)) throw new Unusable("mouth must be [" + (i == 0 ? "x from -120 to 120" : "y from 0 to 140") + "]");
        return (float) v;
    }

    /** The picture for something, or the closest one there is. */
    public Strip strip(String what) {
        Strip s = strips.get(what);
        return s != null ? s : what.equals(HANG) && strips.containsKey(REST) ? strips.get(REST) : strips.get(WALK);
    }

    /** Words for a language tag such as zh-Hant-TW, with the shorter tags and English after it; null when there are none. */
    public Words words(String tag) {
        for (String t = tag; ; t = t.substring(0, t.lastIndexOf('-'))) {
            if (words.containsKey(t)) return words.get(t);
            if (t.indexOf('-') < 0) return words.get("en");
        }
    }
}

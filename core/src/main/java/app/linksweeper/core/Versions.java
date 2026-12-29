package app.linksweeper.core;

/** Compares version names such as 0.9.1 and 0.10.0. */
public final class Versions {
    private Versions() { }

    /** False for anything that is not made of numbers and dots, so an odd tag never announces an update. */
    public static boolean newer(String other, String mine) {
        String form = "\\d{1,6}(\\.\\d{1,6}){0,3}";
        if (!other.matches(form) || !mine.matches(form)) return false;
        String[] a = other.split("\\."), b = mine.split("\\.");
        for (int i = 0; i < Math.max(a.length, b.length); i++) {
            int x = i < a.length ? Integer.parseInt(a[i]) : 0, y = i < b.length ? Integer.parseInt(b[i]) : 0;
            if (x != y) return x > y;
        }
        return false;
    }
}

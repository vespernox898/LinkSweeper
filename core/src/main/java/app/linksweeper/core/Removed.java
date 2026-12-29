package app.linksweeper.core;

/** One parameter that was taken out of a link. */
public record Removed(String name, String value, Kind kind) { }

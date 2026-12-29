package app.linksweeper;

interface IClipDaemon {
    /** Reserved by Shizuku: called when the service is removed or replaced. */
    void destroy() = 16777114;
    void start(in List<String> excludedPackages, int userId) = 1;
    boolean isListening() = 2;
    /** True when what is on the clipboard was put there by the app. */
    boolean isOurs() = 3;
}

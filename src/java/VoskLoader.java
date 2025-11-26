public class VoskLoader {
    private static final String LIB_PATH = "C:\\Users\\Admin\\OneDrive\\Documents\\NetBeansProjects\\SpeechToText\\vosk\\vosk-win64-0.3.45\\libvosk.dll";
    private static boolean loaded = false;

    public static synchronized void ensureLoaded() {
        if (!loaded) {
            try {
                System.load(LIB_PATH);
                loaded = true;
                System.out.println("Vosk native library loaded.");
            } catch (UnsatisfiedLinkError e) {
                System.err.println("Vosk native library already loaded or failed to load: " + e.getMessage());
            }
        }
    }
}

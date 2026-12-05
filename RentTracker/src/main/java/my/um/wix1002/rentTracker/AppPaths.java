package my.um.wix1002.rentTracker;

import java.io.File;
import java.net.URISyntaxException;

public final class AppPaths {
    public static final String CONFIG_NAME = "config.txt";
    public static final String DATA_NAME = "rent_data.txt";
    public static final String RECEIPTS_NAME = "receipts";

    private static final int MAX_PARENT_LEVELS = 5;
    private static final File ROOT = findRoot();

    private AppPaths() {
    }

    public static File file(String relativePath) {
        return new File(ROOT, relativePath);
    }

    public static File resolve(String path) {
        File file = new File(path);
        return file.isAbsolute() ? file : new File(ROOT, path);
    }

    private static File findRoot() {
        File workingDir = new File(System.getProperty("user.dir"));
        File root = searchUpwards(workingDir);
        if (root == null) {
            root = searchUpwards(codeLocation());
        }
        return root != null ? root : workingDir;
    }

    private static File codeLocation() {
        try {
            return new File(AppPaths.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        } catch (URISyntaxException | RuntimeException ex) {
            return null;
        }
    }

    private static File searchUpwards(File start) {
        File dir = start;
        for (int level = 0; dir != null && level < MAX_PARENT_LEVELS; level++) {
            if (new File(dir, CONFIG_NAME).isFile() || new File(dir, DATA_NAME).isFile() || new File(dir, "src").isDirectory()) {
                return dir;
            }
            dir = dir.getParentFile();
        }
        return null;
    }
}
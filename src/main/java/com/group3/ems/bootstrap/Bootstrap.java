package com.group3.ems.bootstrap;

/**
 * @author group3
 */
import com.group3.ems.MainApp;

import java.io.IOException;
import java.io.InputStream;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.CodeSource;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Marking-safe launcher.
 *
 * Markers run: java -jar ems.jar
 * This bootstrap will:
 * - detect OS/arch
 * - extract the matching JavaFX runtime jars embedded in this jar
 * - relaunch Java with --module-path/--add-modules internally (no flags required by marker)
 */
public final class Bootstrap {

    private static final String APP_MAIN_CLASS = "com.group3.ems.MainApp";
    private static final String EMBEDDED_JFX_DIR = "/javafx-lib";

    private Bootstrap() {
    }

    public static void main(String[] args) throws Exception {
        // If JavaFX is already available as modules in the runtime (e.g., Liberica Full), run directly.
        if (hasJavaFxModules()) {
            MainApp.main(args);
            return;
        }

        String platform = detectJavaFxPlatform();
        Path tempDir = Files.createTempDirectory("ems-javafx-" + platform + "-");
        tempDir.toFile().deleteOnExit();

        // These are the minimum modules this app uses (controls + fxml pulls graphics/base as transitive).
        // We still ship all four jars per platform for safety.
        List<String> jars = List.of(
                "javafx-base-" + platform + ".jar",
                "javafx-graphics-" + platform + ".jar",
                "javafx-controls-" + platform + ".jar",
                "javafx-fxml-" + platform + ".jar"
        );

        for (String jar : jars) {
            extractResource(EMBEDDED_JFX_DIR + "/" + platform + "/" + jar, tempDir.resolve(jar));
        }

        String javaBin = resolveJavaBin();
        String selfJar = resolveSelfJarPath();

        // Relaunch with module path pointing at extracted JavaFX runtime jars.
        List<String> cmd = new java.util.ArrayList<>();
        cmd.add(javaBin);
        cmd.add("--module-path");
        cmd.add(tempDir.toAbsolutePath().toString());
        cmd.add("--add-modules");
        cmd.add("javafx.controls,javafx.fxml");
        cmd.add("-cp");
        cmd.add(selfJar);
        cmd.add(APP_MAIN_CLASS);
        if (args != null) {
            cmd.addAll(List.of(args));
        }

        ProcessBuilder pb = new ProcessBuilder(cmd);
        pb.inheritIO();
        Process p = pb.start();
        int code = p.waitFor();
        System.exit(code);
    }

    private static boolean hasJavaFxModules() {
        try {
            Optional<Module> graphics = ModuleLayer.boot().findModule("javafx.graphics");
            return graphics.isPresent();
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static String detectJavaFxPlatform() {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        String arch = System.getProperty("os.arch", "").toLowerCase(Locale.ROOT);

        if (os.contains("win")) return "win";
        if (os.contains("mac") || os.contains("darwin")) {
            if (arch.contains("aarch64") || arch.contains("arm64")) return "mac-aarch64";
            return "mac";
        }
        // Default to linux for unix-like
        return "linux";
    }

    private static void extractResource(String resourcePath, Path target) throws IOException {
        try (InputStream in = Bootstrap.class.getResourceAsStream(resourcePath)) {
            if (in == null) {
                throw new IOException("Missing embedded JavaFX runtime: " + resourcePath);
            }
            Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
            target.toFile().deleteOnExit();
        }
    }

    private static String resolveJavaBin() {
        String home = System.getProperty("java.home");
        String exe = isWindows() ? "java.exe" : "java";
        return Path.of(home, "bin", exe).toAbsolutePath().toString();
    }

    private static boolean isWindows() {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        return os.contains("win");
    }

    private static String resolveSelfJarPath() throws URISyntaxException {
        CodeSource cs = Bootstrap.class.getProtectionDomain().getCodeSource();
        if (cs == null || cs.getLocation() == null) {
            throw new IllegalStateException("Cannot resolve running jar location.");
        }
        return Path.of(cs.getLocation().toURI()).toAbsolutePath().toString();
    }
}



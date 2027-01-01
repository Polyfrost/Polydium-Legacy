package org.polyfrost.polydium.early;

import static org.lwjgl.system.MemoryUtil.memAddress;
import static org.lwjgl.system.MemoryUtil.memFree;
import static org.lwjgl.system.MemoryUtil.memUTF16;

import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.jspecify.annotations.NullUnmarked;
import org.lwjgl.system.APIUtil;
import org.lwjgl.system.JNI;
import org.lwjgl.system.SharedLibrary;
import org.polyfrost.polydium.vulkan.vk.Vk;

/** Chooses the graphics API of a launch and remembers how Vulkan did, in small files under {@code <gameDir>/polydium}. */
// null annotations are left out while the renderer is in development
@NullUnmarked
public final class EarlyVulkan {
    private static final Logger LOGGER = LogManager.getLogger("Polydium");

    // States of the auto-vulkan file. Without the file nothing was decided yet.
    // PENDING: switched to Vulkan automatically, the first launch is not checked yet.
    // OPENGL: OpenGL was selected because there is no discrete GPU, decided again once there is one.
    // CHECKED: settled, the saved graphics API is the player's own.
    // FAILED: a Vulkan start failed, not tried again until the player picks Vulkan.
    private static final String PENDING = "", OPENGL = "opengl", CHECKED = "checked", FAILED = "vulkan-failed";

    private static final Pattern STACK_FRAME = Pattern.compile("^\\s+at (?:\\S*//)?([\\w.$]+)\\.[\\w$<>]+\\(");

    private static String api;
    private static boolean probed;
    private static String unavailableReason;
    private static boolean openGlOnce;
    private static boolean backendChanged;
    private static boolean promptPending;
    private static String backend;
    private static String loadPreference;
    private static boolean preferenceChanged;
    private static String switchedTo;

    private EarlyVulkan() {
    }

    /** Whether {@code -Dpolydium.disable}, a comma separated list of parts of names, turns this feature or mixin off. */
    public static boolean disabled(String name) {
        for (String part : System.getProperty("polydium.disable", "").split(",")) {
            part = part.strip();
            if (!part.isEmpty() && (name.contains(part) || part.contains(name))) return true;
        }
        return false;
    }

    /** Whether this launch renders through Vulkan. Called once, before a GL class loads. */
    public static boolean startsOnVulkan() {
        boolean vulkan = selectsVulkan();
        if (vulkan) {
            String reason = probe();
            vulkan = settle(reason, Vk.integrated);
        } else if (PENDING.equals(markerState())) {
            write("auto-vulkan", CHECKED);
        }
        // The window marks the start again, so a crash of another mod before that doesn't count against Vulkan.
        markVulkanStart(false);
        promptPending = markerState() == null && !exists("vulkan-prompt") && Boolean.TRUE.equals(vulkanEligible())
                && probeGuarded() && unavailableReason == null;
        return vulkan;
    }

    /** Whether Vulkan is the graphics API to start with, after the automatic choice and the recovery from a crash. */
    public static boolean selectsVulkan() {
        try {
            decide();
        } catch (IOException | RuntimeException e) {
            LOGGER.warn("Could not choose a graphics API", e);
        }
        if (disabled("VulkanBackendList")) return false;
        boolean vulkan = "vulkan".equals(graphicsApi());
        if (vulkan && Files.exists(file("vulkan-start")) && !endedElsewhere()) {
            vulkan = false;
            if (delete("vulkan-worked")) {
                LOGGER.warn("Last Vulkan startup did not finish: starting on OpenGL once, keeping Vulkan selected");
                openGlOnce = true;
            } else {
                fail("last game startup did not finish", "default");
            }
        }
        markVulkanStart(vulkan);
        return vulkan;
    }

    private static void decide() throws IOException {
        if (disabled("AutoVulkan")) return;
        carryPackGraphicsApi();
        String state = markerState();
        boolean automaticOpenGl = OPENGL.equals(state) && "opengl".equals(graphicsApi());
        if (!automaticOpenGl && (state != null || !"default".equals(graphicsApi()))) return;
        Boolean vulkan = vulkanEligible();
        if (vulkan == null || automaticOpenGl && !vulkan) return;
        if (vulkan) {
            write("auto-vulkan", PENDING);
            backendChanged = Files.exists(FabricLoader.getInstance().getGameDir().resolve("options.txt"));
            setGraphicsApi("vulkan");
        } else {
            // The choice first, so that a failed write leaves the decision open for the next launch.
            if (setGraphicsApi("opengl")) write("auto-vulkan", OPENGL);
        }
    }

    /** Finishes an automatic switch with the result of the probe. False when this launch has to stay on OpenGL. */
    public static boolean settle(String reason, boolean integrated) {
        if (PENDING.equals(markerState())) {
            if (reason != null) {
                fail("automatic Vulkan switch failed", "default");
            } else if (integrated && !appleArm()) {
                fail("automatic Vulkan switch picked an integrated GPU", "opengl");
                return false;
            } else {
                write("auto-vulkan", CHECKED);
            }
        }
        return reason == null;
    }

    private static void fail(String reason, String fallback) {
        LOGGER.warn("Undoing automatic Vulkan switch: {}", reason);
        backendChanged = true;
        write("auto-vulkan", FAILED);
        setGraphicsApi(fallback);
    }

    /** Written before anything that can crash the process inside a driver, and removed once the game has loaded. */
    public static void markVulkanStart(boolean vulkan) {
        if (vulkan) write("vulkan-start", "");
        else delete("vulkan-start");
    }

    public static void refused(String driver, String reason) {
        write("vulkan-refused", driver + "\n" + reason);
        markVulkanStart(false);
    }

    private static String refusal() {
        String saved = read("vulkan-refused");
        if (saved == null) return null;
        String[] lines = saved.split("\n", 2);
        if (lines.length == 2 && lines[0].equals(Vk.driverId)) return lines[1];
        delete("vulkan-refused");
        return null;
    }

    /** A crash outside of rendering says nothing about Vulkan. */
    public static void crashed(Throwable t) {
        if (!renderCrash(t)) markVulkanStart(false);
    }

    public static boolean renderCrash(Throwable t) {
        for (int depth = 0; t != null && depth < 32; t = t.getCause(), depth++) {
            for (StackTraceElement frame : t.getStackTrace()) {
                // Game code below the event pump is an input callback, whatever rendered further out.
                if (eventPump(frame.getClassName())) break;
                if (renderer(frame.getClassName())) return true;
            }
        }
        return false;
    }

    private static boolean eventPump(String className) {
        return className.startsWith("org.lwjgl.sdl.SDLEvents");
    }

    private static boolean renderer(String className) {
        return className.toLowerCase(Locale.ROOT).contains("vulkan");
    }

    /** Called after the first complete frame. */
    public static void loadFinished(boolean vulkan) {
        markVulkanStart(false);
        if (vulkan) write("vulkan-worked", "");
        backend = vulkan ? "vulkan" : "opengl";
        loadPreference = graphicsApi();
        if (openGlOnce) return;
        String expected = read("expected-backend");
        String requested = requestedBackend(loadPreference);
        String previous = expected != null && expected.startsWith("any:") ? expected.substring("any:".length()) : null;
        boolean unknown = expected == null || previous != null;
        boolean switched = unknown
                ? (backendChanged || requested != null && !requested.equals(backend)) && !backend.equals(previous)
                : !expected.equals(backend);
        if (!switched) {
            write("expected-backend", backend);
        } else {
            switchedTo = backend;
            // Keeps the notice for the next launch when this one ends before it was shown.
            if (unknown) write("expected-backend", vulkan ? "opengl" : "vulkan");
        }
    }

    /** The API the game switched to without the player knowing yet, or null. */
    public static String switchedTo() {
        return switchedTo;
    }

    public static void switchShown() {
        switchedTo = null;
        write("expected-backend", backend);
    }

    /** Whether to offer Vulkan once a world is open. */
    public static boolean promptPending() {
        return promptPending;
    }

    public static void promptDone() {
        promptPending = false;
        writeShared("vulkan-prompt");
    }

    /** The player chose a graphics API, which applies from the next launch on. */
    public static void pick(String value) {
        if (value.equals("vulkan")) delete("vulkan-refused");
        if (OPENGL.equals(markerState())) write("auto-vulkan", CHECKED);
        if (!setGraphicsApi(value) || !preferenceChanged && value.equals(loadPreference)) return;
        preferenceChanged = true;
        switchedTo = null;
        String requested = requestedBackend(value);
        write("expected-backend", requested != null ? requested : "any:" + backend);
    }

    private static String requestedBackend(String preference) {
        return preference.equals("vulkan") || preference.equals("opengl") ? preference : null;
    }

    public static String graphicsApi() {
        if (api == null) {
            String saved = read("graphics-api");
            api = saved == null ? "default" : saved;
        }
        return api;
    }

    private static boolean setGraphicsApi(String value) {
        if (!write("graphics-api", value)) return false;
        api = value;
        // Vulkan is only written after a failure if the player chose it, and a new failure records itself again.
        if (value.equals("vulkan") && FAILED.equals(markerState())) write("auto-vulkan", CHECKED);
        return true;
    }

    private static String markerState() {
        return read("auto-vulkan");
    }

    /** Whether this machine runs the game faster with Vulkan, or null when that can't be found out. */
    private static Boolean vulkanEligible() {
        String forced = System.getProperty("polydium.vulkanEligible");
        if (forced != null) return Boolean.parseBoolean(forced);
        if (appleArm()) return true;
        if (!discreteGpuKnown()) {
            if (!probeGuarded()) return null;
            write("discrete-gpu", Boolean.toString(Vk.discreteGpu));
        }
        return Boolean.parseBoolean(read("discrete-gpu"));
    }

    private static boolean discreteGpuKnown() {
        try {
            return Files.getLastModifiedTime(file("discrete-gpu")).toInstant().isAfter(Instant.now().minus(Duration.ofDays(30)));
        } catch (IOException e) {
            return false;
        }
    }

    private static boolean appleArm() {
        return System.getProperty("os.name", "").startsWith("Mac") && "aarch64".equals(System.getProperty("os.arch"));
    }

    /** Probes on a launch that has no vulkan-start file to recover with. False when an earlier probe crashed the game. */
    private static boolean probeGuarded() {
        if (probed) return true;
        if (exists("vulkan-probe")) return false;
        // Java can't catch a native crash in the probe, and the file it leaves behind keeps it from repeating every launch.
        Path guard = writeShared("vulkan-probe");
        if (guard == null) return false;
        probe();
        try {
            Files.delete(guard);
        } catch (IOException e) {
            LOGGER.warn("Could not delete {}", guard, e);
        }
        return true;
    }

    private static String probe() {
        if (!probed) {
            probed = true;
            showSwitchableGpus();
            unavailableReason = Vk.probe();
            if (unavailableReason == null) unavailableReason = refusal();
        }
        return unavailableReason;
    }

    /** Why Vulkan can't start here, or null when it can or was not tried in this launch. */
    public static String unavailableReason() {
        return unavailableReason;
    }

    public static void unavailable(String reason) {
        unavailableReason = reason;
        promptPending = false;
    }

    /** AMD's Vulkan layer for laptops with two GPUs hides one of them unless this variable is set. */
    private static void showSwitchableGpus() {
        if (!System.getProperty("os.name", "").startsWith("Windows")) return;
        try (SharedLibrary kernel32 = APIUtil.apiCreateLibrary("kernel32")) {
            if (windowsPrefersPowerSaving()) return;
            // Java can't change the environment of its own process.
            long setEnv = kernel32.getFunctionAddress("SetEnvironmentVariableW");
            ByteBuffer key = memUTF16("DISABLE_LAYER_AMD_SWITCHABLE_GRAPHICS_1");
            ByteBuffer value = memUTF16("1");
            JNI.callPPI(memAddress(key), memAddress(value), setEnv);
            memFree(key);
            memFree(value);
        } catch (IOException | RuntimeException | LinkageError e) {
            LOGGER.warn("Could not show switchable GPUs", e);
        }
    }

    private static boolean windowsPrefersPowerSaving() throws IOException {
        String exe = ProcessHandle.current().info().command().orElse(null);
        if (exe == null) return false;
        Process reg = new ProcessBuilder("reg", "query", "HKCU\\Software\\Microsoft\\DirectX\\UserGpuPreferences", "/v", exe).redirectErrorStream(true).start();
        return new String(reg.getInputStream().readAllBytes(), StandardCharsets.UTF_8).contains("GpuPreference=1;");
    }

    private static void carryPackGraphicsApi() throws IOException {
        if (Files.exists(file("graphics-api"))) return;
        FabricLoader loader = FabricLoader.getInstance();
        Path config = loader.getConfigDir();
        List<String> mods = new ArrayList<>();
        for (ModContainer mod : loader.getAllMods()) {
            mods.add(mod.getMetadata().getId());
            mods.addAll(mod.getMetadata().getProvides());
        }
        Path pack = firstCopied(config, mods, "polydium/graphics-api");
        if (pack == null && mods.contains("defaultoptions")) {
            String extra = "defaultoptions/extra/polydium/graphics-api";
            pack = Files.exists(config.resolve(extra)) ? config.resolve(extra) : firstCopied(config, mods, "config/" + extra);
        }
        if (pack == null) return;
        Files.createDirectories(file("graphics-api").getParent());
        Files.copy(pack, file("graphics-api"));
    }

    private static Path firstCopied(Path config, List<String> mods, String file) {
        for (String id : mods) {
            Path copied = switch (id) {
                case "yosbr" -> config.resolve("yosbr").resolve(file);
                case "config_manager" -> config.resolve("modpack_defaults").resolve(file);
                default -> null;
            };
            if (copied != null && Files.exists(copied)) return copied;
        }
        return null;
    }

    /** Whether the unfinished start ended for a reason that says nothing about Vulkan. Mods like CrashPatch keep such a crash away from {@link #crashed}. */
    private static boolean endedElsewhere() {
        try {
            Instant startedAt = modified(file("vulkan-start"));
            Path game = FabricLoader.getInstance().getGameDir().toAbsolutePath().normalize();
            Path working = Path.of("").toAbsolutePath();
            Set<Path> directories = new LinkedHashSet<>(List.of(game, game.resolve("crash-reports"), working, working.resolve("crash-reports")));
            List<Path> reports = since(startedAt, directories, "crash-.*-client\\.txt");
            String names = "hs_err_pid\\d+\\.log";
            for (String argument : ManagementFactory.getRuntimeMXBean().getInputArguments()) {
                if (!argument.startsWith("-XX:ErrorFile=")) continue;
                Path errorFile = Path.of(argument.substring("-XX:ErrorFile=".length())).toAbsolutePath().normalize();
                directories.add(errorFile.getParent());
                names += "|" + Arrays.stream(errorFile.getFileName().toString().split("%p", -1)).map(Pattern::quote).collect(Collectors.joining("\\d+"));
            }
            List<Path> nativeCrashes = since(startedAt, directories, names);
            if (reports.isEmpty()) {
                // Java reports a system without memory as a native crash.
                for (Path log : nativeCrashes) {
                    if (Files.readString(log, StandardCharsets.ISO_8859_1).contains("There is insufficient memory for the Java Runtime Environment to continue")) return true;
                }
                return false;
            }
            Path report = reports.getLast();
            if (!nativeCrashes.isEmpty() && modified(nativeCrashes.getLast()).isAfter(modified(report))) return false;
            return startupCrashElsewhere(Files.readString(report, StandardCharsets.ISO_8859_1).lines().toList());
        } catch (IOException | RuntimeException e) {
            LOGGER.warn("Could not look for crash reports", e);
        }
        return false;
    }

    private static boolean startupCrashElsewhere(List<String> report) {
        int end = report.indexOf("A detailed walkthrough of the error, its code path and all known details is as follows:");
        if (end < 0 || !report.contains("Description: Initializing game")) return false;
        boolean frames = false, belowPump = false;
        for (String line : report.subList(0, end)) {
            if (line.startsWith("Caused by:")) belowPump = false;
            Matcher frame = STACK_FRAME.matcher(line);
            if (!frame.find()) continue;
            frames = true;
            belowPump |= eventPump(frame.group(1));
            if (!belowPump && renderer(frame.group(1))) return false;
        }
        return frames;
    }

    /** Files with a matching name that were written since then, oldest first. */
    private static List<Path> since(Instant then, Set<Path> directories, String names) throws IOException {
        Pattern pattern = Pattern.compile(names);
        Map<Path, Instant> found = new HashMap<>();
        for (Path directory : directories) {
            if (!Files.isDirectory(directory)) continue;
            try (Stream<Path> files = Files.list(directory)) {
                for (Path file : files.filter(file -> pattern.matcher(file.getFileName().toString()).matches() && Files.isRegularFile(file)).toList()) {
                    Instant at = modified(file);
                    if (!at.isBefore(then)) found.put(file, at);
                }
            }
        }
        return found.entrySet().stream().sorted(Map.Entry.comparingByValue()).map(Map.Entry::getKey).toList();
    }

    private static Instant modified(Path file) throws IOException {
        return Files.getLastModifiedTime(file).toInstant();
    }

    private static Path file(String name) {
        return FabricLoader.getInstance().getGameDir().resolve("polydium").resolve(name);
    }

    private static String read(String name) {
        try {
            return Files.readString(file(name)).strip();
        } catch (IOException e) {
            return null;
        }
    }

    private static boolean write(String name, String value) {
        try {
            Files.createDirectories(file(name).getParent());
            Files.writeString(file(name), value);
            return true;
        } catch (IOException e) {
            LOGGER.warn("Could not write {}", file(name), e);
            return false;
        }
    }

    private static boolean delete(String name) {
        try {
            return Files.deleteIfExists(file(name));
        } catch (IOException e) {
            LOGGER.warn("Could not delete {}", file(name), e);
            return false;
        }
    }

    private static boolean exists(String name) {
        return shared(name).stream().anyMatch(Files::exists);
    }

    private static Path writeShared(String name) {
        for (Path path : shared(name)) {
            try {
                Files.createDirectories(path.getParent());
                Files.writeString(path, "");
                return path;
            } catch (IOException e) {
                LOGGER.warn("Could not write {}", path, e);
            }
        }
        return null;
    }

    /** Where files go that count for every instance of this user, with the game directory as the fallback. */
    private static List<Path> shared(String name) {
        try {
            String home = System.getProperty("user.home");
            String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
            Path directory;
            if (os.startsWith("windows")) {
                String appData = System.getenv("APPDATA");
                directory = Path.of(appData != null ? appData : home, "Polydium");
            } else if (os.startsWith("mac")) {
                directory = Path.of(home, "Library", "Application Support", "Polydium");
            } else {
                String xdg = System.getenv("XDG_CONFIG_HOME");
                directory = (xdg != null && !xdg.isBlank() ? Path.of(xdg) : Path.of(home, ".config")).resolve("polydium");
            }
            return List.of(directory.resolve(name), file(name));
        } catch (RuntimeException e) {
            return List.of(file(name));
        }
    }
}

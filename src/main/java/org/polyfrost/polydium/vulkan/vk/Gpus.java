package org.polyfrost.polydium.vulkan.vk;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.regex.Pattern;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.Platform;
import org.lwjgl.system.windows.DISPLAY_DEVICE;
import org.lwjgl.system.windows.User32;
import org.lwjgl.vulkan.VK12;
import org.lwjgl.vulkan.VK14;

/** Knows which GPUs must not run the renderer. */
public final class Gpus {
    private static final int AMD = 0x1002, NVIDIA = 0x10DE, INTEL = 0x8086;
    private static final Pattern DISCRETE = Pattern.compile("nvidia|geforce|arc (pro )?(a\\d{2,3}|b[5-9]\\d{1,2})"
        + "|radeont? rx(?! ?vega)|radeont? rx vega( 56| 64|$)|radeon vii|vega frontier|radeon (ai )?pro (wx? ?\\d{4}|r\\d{4})");

    private Gpus() {
    }

    /** Drivers that offer Vulkan but draw wrong or crash. Minecraft 26.4 refuses the same ones. */
    public static boolean broken(int driver, int vendor, int device) {
        return switch (driver) {
            // Ivy Bridge, Haswell, Bay Trail, Broadwell and Cherry View through Metal.
            case VK12.VK_DRIVER_ID_MOLTENVK -> vendor == INTEL && switch (device >>> 8) {
                case 0x01, 0x04, 0x0A, 0x0D, 0x0F, 0x16, 0x22 -> true;
                default -> false;
            };
            // Vulkan on top of Direct3D 12, for GPUs that have a driver of their own.
            case VK14.VK_DRIVER_ID_MESA_DOZEN -> vendor == AMD || vendor == 0x1022 || vendor == NVIDIA || vendor == 0x12D2;
            default -> false;
        };
    }

    /** The discrete GPU that OpenGL can use although Vulkan is left with the given integrated one, or null. */
    static String fasterOnOpenGl(int vendor, int device, String skipped) {
        return switch (Platform.get()) {
            case WINDOWS -> skipped != null ? skipped : discreteOnWindows();
            case LINUX -> discreteOnLinux(Path.of("/sys/bus/pci/devices"), vendor, device);
            default -> null;
        };
    }

    private static String discreteOnWindows() {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            DISPLAY_DEVICE display = DISPLAY_DEVICE.calloc(stack);
            for (int i = 0; User32.EnumDisplayDevices((CharSequence) null, i, display.cb(DISPLAY_DEVICE.SIZEOF), 0); i++) {
                String name = display.DeviceStringString();
                if (discrete(name)) return name;
            }
        }
        return null;
    }

    /** OpenGL on Linux runs on the GPU that drives the screen, even next to a faster one. */
    public static String discreteOnLinux(Path devices, int vendor, int device) {
        try (DirectoryStream<Path> list = Files.newDirectoryStream(devices)) {
            for (Path path : list) {
                Path boot = path.resolve("boot_vga");
                if (!Files.exists(boot) || !Files.readString(boot).strip().equals("1")) continue;
                int bootVendor = Integer.decode(Files.readString(path.resolve("vendor")).strip());
                int bootDevice = Integer.decode(Files.readString(path.resolve("device")).strip());
                if ((bootVendor == AMD || bootVendor == NVIDIA) && (bootVendor != vendor || bootDevice != device)) {
                    return "GPU " + Integer.toHexString(bootVendor) + ":" + Integer.toHexString(bootDevice);
                }
            }
        } catch (IOException | NumberFormatException e) {
            Vk.LOGGER.debug("Could not list the GPUs", e);
        }
        return null;
    }

    public static boolean discrete(String name) {
        return DISCRETE.matcher(name.toLowerCase(Locale.ROOT).replaceAll("\\((tm|r)\\)", " ").replaceAll("\\s+", " ").strip()).find();
    }
}

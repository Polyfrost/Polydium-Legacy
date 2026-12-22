package org.polyfrost.polydium.vulkan.vk;

import static org.lwjgl.system.MemoryUtil.memAddress;
import static org.lwjgl.system.MemoryUtil.memUTF8;

import java.nio.IntBuffer;
import java.nio.LongBuffer;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.lwjgl.PointerBuffer;
import org.lwjgl.sdl.SDLVulkan;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.util.vma.Vma;
import org.lwjgl.util.vma.VmaAllocatorCreateInfo;
import org.lwjgl.util.vma.VmaVulkanFunctions;
import org.lwjgl.vulkan.EXTDebugUtils;
import org.lwjgl.vulkan.KHRSurface;
import org.lwjgl.vulkan.VK12;
import org.lwjgl.vulkan.VkApplicationInfo;
import org.lwjgl.vulkan.VkDebugUtilsMessengerCallbackDataEXT;
import org.lwjgl.vulkan.VkDebugUtilsMessengerCallbackEXT;
import org.lwjgl.vulkan.VkDebugUtilsMessengerCreateInfoEXT;
import org.lwjgl.vulkan.VkDevice;
import org.lwjgl.vulkan.VkDeviceCreateInfo;
import org.lwjgl.vulkan.VkDeviceQueueCreateInfo;
import org.lwjgl.vulkan.VkExtensionProperties;
import org.lwjgl.vulkan.VkInstance;
import org.lwjgl.vulkan.VkInstanceCreateInfo;
import org.lwjgl.vulkan.VkLayerProperties;
import org.lwjgl.vulkan.VkPhysicalDevice;
import org.lwjgl.vulkan.VkPhysicalDeviceDriverProperties;
import org.lwjgl.vulkan.VkPhysicalDeviceDynamicRenderingFeaturesKHR;
import org.lwjgl.vulkan.VkPhysicalDeviceExtendedDynamicStateFeaturesEXT;
import org.lwjgl.vulkan.VkPhysicalDeviceFeatures;
import org.lwjgl.vulkan.VkPhysicalDeviceFeatures2;
import org.lwjgl.vulkan.VkPhysicalDeviceIndexTypeUint8FeaturesEXT;
import org.lwjgl.vulkan.VkPhysicalDeviceLimits;
import org.lwjgl.vulkan.VkPhysicalDeviceMultiDrawFeaturesEXT;
import org.lwjgl.vulkan.VkPhysicalDevicePortabilitySubsetFeaturesKHR;
import org.lwjgl.vulkan.VkPhysicalDeviceProperties;
import org.lwjgl.vulkan.VkPhysicalDeviceProperties2;
import org.lwjgl.vulkan.VkPhysicalDeviceSynchronization2FeaturesKHR;
import org.lwjgl.vulkan.VkPhysicalDeviceVertexAttributeDivisorFeaturesEXT;
import org.lwjgl.vulkan.VkPhysicalDeviceVulkan11Features;
import org.lwjgl.vulkan.VkPhysicalDeviceVulkan12Features;
import org.lwjgl.vulkan.VkQueue;
import org.lwjgl.vulkan.VkQueueFamilyProperties;
import org.polyfrost.polydium.vulkan.gl.GlDraw;
import org.polyfrost.polydium.vulkan.gl.GlPrograms;

/** Instance, device and capabilities. Everything is set once by {@link #init}. */
public final class Vk {
    public static final Logger LOGGER = LogManager.getLogger("Polydium Vulkan");
    public static final boolean VALIDATION = Boolean.getBoolean("polydium.vulkan.validation");
    private static final boolean SOFTWARE = Boolean.getBoolean("polydium.vulkan.software");

    /** Where caches that survive a restart go, or null to keep none. */
    public static Path cacheDirectory;

    public static VkInstance instance;
    public static VkPhysicalDevice physicalDevice;
    public static VkDevice device;
    public static VkQueue queue;
    public static int queueFamily;
    public static long vma;
    public static long surface;

    public static String deviceName = "", vendorName = "", driverInfo = "";
    public static int vendorId;
    public static boolean moltenVk, integrated, unifiedMemory;
    public static boolean pushDescriptors, wideLines, logicOp, fillModeNonSolid, multiDraw, indirectDraws;
    public static boolean geometryShader, clipDistance, indexUint8, triangleFans, occlusionQueryPrecise, independentBlend, instanceDivisor;
    public static float maxLineWidth, maxPointSize, timestampPeriod, maxAnisotropy;
    public static int minUniformAlignment, minTexelAlignment, minStorageAlignment, maxTextureSize, maxColorAttachments, maxVertexAttributes;
    /** Validation errors reported so far; the harness fails when this is not 0. */
    public static int validationErrors;

    private static String skippedDiscrete;
    private static long messenger;
    private static VkDebugUtilsMessengerCallbackEXT messengerCallback;

    private Vk() {
    }

    /** Creates instance and device. With {@code window == 0} the device is headless. Throws when Vulkan cannot be used. */
    public static void init(long window) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            createInstance(stack, window);
            if (window != 0) {
                LongBuffer handle = stack.mallocLong(1);
                if (!SDLVulkan.SDL_Vulkan_CreateSurface(window, instance, null, handle)) {
                    throw new IllegalStateException("SDL could not create a Vulkan surface");
                }
                surface = handle.get(0);
            }
            pickDevice(stack);
            createDevice(stack);
            createAllocator(stack);
        }
        Ring.init();
        Frames.init();
        LOGGER.info("Vulkan on {} ({})", deviceName, pushDescriptors ? "push descriptors" : "descriptor sets");
    }

    private static void createInstance(MemoryStack stack, long window) {
        Set<String> available = new HashSet<>();
        IntBuffer count = stack.mallocInt(1);
        check(VK12.vkEnumerateInstanceExtensionProperties((String) null, count, null), "list instance extensions");
        try (VkExtensionProperties.Buffer list = VkExtensionProperties.malloc(count.get(0))) {
            check(VK12.vkEnumerateInstanceExtensionProperties((String) null, count, list), "list instance extensions");
            for (int i = 0; i < count.get(0); i++) available.add(list.get(i).extensionNameString());
        }
        Set<String> enabled = new HashSet<>();
        if (window != 0) {
            PointerBuffer needed = SDLVulkan.SDL_Vulkan_GetInstanceExtensions();
            if (needed == null) throw new IllegalStateException("SDL has no Vulkan support here");
            for (int i = 0; i < needed.remaining(); i++) enabled.add(memUTF8(needed.get(i)));
        }
        boolean portability = available.contains("VK_KHR_portability_enumeration");
        if (portability) enabled.add("VK_KHR_portability_enumeration");
        PointerBuffer layers = null;
        if (VALIDATION) {
            check(VK12.vkEnumerateInstanceLayerProperties(count, null), "list layers");
            try (VkLayerProperties.Buffer list = VkLayerProperties.malloc(count.get(0))) {
                check(VK12.vkEnumerateInstanceLayerProperties(count, list), "list layers");
                for (int i = 0; i < count.get(0); i++) {
                    if (list.get(i).layerNameString().equals("VK_LAYER_KHRONOS_validation")) {
                        layers = stack.pointers(stack.UTF8("VK_LAYER_KHRONOS_validation"));
                    }
                }
            }
            if (layers == null) LOGGER.warn("Validation layer not found");
            if (available.contains("VK_EXT_debug_utils") || layers != null) enabled.add("VK_EXT_debug_utils");
        }
        VkInstanceCreateInfo info = VkInstanceCreateInfo.calloc(stack).sType$Default()
            .flags(portability ? 1 : 0)
            .pApplicationInfo(VkApplicationInfo.calloc(stack).sType$Default()
                .pApplicationName(stack.UTF8("Minecraft 1.8.9")).pEngineName(stack.UTF8("Polydium")).apiVersion(VK12.VK_API_VERSION_1_2))
            .ppEnabledExtensionNames(strings(stack, enabled))
            .ppEnabledLayerNames(layers);
        PointerBuffer handle = stack.mallocPointer(1);
        check(VK12.vkCreateInstance(info, null, handle), "create the instance");
        instance = new VkInstance(handle.get(0), info);
        if (enabled.contains("VK_EXT_debug_utils")) {
            messengerCallback = VkDebugUtilsMessengerCallbackEXT.create((severity, types, data, user) -> {
                String text = VkDebugUtilsMessengerCallbackDataEXT.create(data).pMessageString();
                if ((severity & EXTDebugUtils.VK_DEBUG_UTILS_MESSAGE_SEVERITY_ERROR_BIT_EXT) != 0) {
                    validationErrors++;
                    LOGGER.error(text, new Throwable());
                } else {
                    LOGGER.warn(text);
                }
                return 0;
            });
            LongBuffer out = stack.mallocLong(1);
            check(EXTDebugUtils.vkCreateDebugUtilsMessengerEXT(instance, VkDebugUtilsMessengerCreateInfoEXT.calloc(stack).sType$Default()
                .messageSeverity(EXTDebugUtils.VK_DEBUG_UTILS_MESSAGE_SEVERITY_ERROR_BIT_EXT | EXTDebugUtils.VK_DEBUG_UTILS_MESSAGE_SEVERITY_WARNING_BIT_EXT)
                .messageType(EXTDebugUtils.VK_DEBUG_UTILS_MESSAGE_TYPE_VALIDATION_BIT_EXT)
                .pfnUserCallback(messengerCallback), null, out), "create the debug messenger");
            messenger = out.get(0);
        }
    }

    private static void pickDevice(MemoryStack stack) {
        IntBuffer count = stack.mallocInt(1);
        check(VK12.vkEnumeratePhysicalDevices(instance, count, null), "list devices");
        PointerBuffer handles = stack.mallocPointer(Math.max(1, count.get(0)));
        if (count.get(0) > 0) check(VK12.vkEnumeratePhysicalDevices(instance, count, handles), "list devices");
        int bestScore = 0;
        String rejected = "no Vulkan device";
        for (int i = 0; i < count.get(0); i++) {
            VkPhysicalDevice candidate = new VkPhysicalDevice(handles.get(i), instance);
            VkPhysicalDeviceProperties properties = VkPhysicalDeviceProperties.malloc(stack);
            VK12.vkGetPhysicalDeviceProperties(candidate, properties);
            String name = properties.deviceNameString();
            Set<String> extensions = extensions(candidate);
            String missing = null;
            if (properties.apiVersion() < VK12.VK_API_VERSION_1_2) missing = "Vulkan 1.2";
            if (properties.deviceType() == VK12.VK_PHYSICAL_DEVICE_TYPE_CPU && !SOFTWARE) missing = "a GPU";
            for (String needed : new String[]{"VK_KHR_dynamic_rendering", "VK_KHR_synchronization2", "VK_EXT_extended_dynamic_state", "VK_KHR_swapchain"}) {
                if (missing == null && !extensions.contains(needed)) missing = needed;
            }
            if (missing == null) {
                VkPhysicalDeviceDriverProperties driver = VkPhysicalDeviceDriverProperties.calloc(stack).sType$Default();
                VK12.vkGetPhysicalDeviceProperties2(candidate, VkPhysicalDeviceProperties2.calloc(stack).sType$Default().pNext(driver));
                if (Gpus.broken(driver.driverID(), properties.vendorID(), properties.deviceID())) missing = "a working driver";
            }
            int family = missing == null ? graphicsFamily(stack, candidate) : -1;
            if (missing == null && family < 0) missing = "a graphics queue that can present";
            if (missing != null) {
                rejected = name + " lacks " + missing;
                LOGGER.info("Skipping {}", rejected);
                if (properties.deviceType() == VK12.VK_PHYSICAL_DEVICE_TYPE_DISCRETE_GPU) skippedDiscrete = name;
                continue;
            }
            int score = switch (properties.deviceType()) {
                case VK12.VK_PHYSICAL_DEVICE_TYPE_DISCRETE_GPU -> 4;
                case VK12.VK_PHYSICAL_DEVICE_TYPE_INTEGRATED_GPU -> 3;
                case VK12.VK_PHYSICAL_DEVICE_TYPE_VIRTUAL_GPU -> 2;
                default -> 1;
            };
            if (score > bestScore) {
                bestScore = score;
                physicalDevice = candidate;
                queueFamily = family;
            }
        }
        if (physicalDevice == null) throw new IllegalStateException("Vulkan unavailable: " + rejected);
    }

    private static int graphicsFamily(MemoryStack stack, VkPhysicalDevice candidate) {
        IntBuffer count = stack.mallocInt(1);
        VK12.vkGetPhysicalDeviceQueueFamilyProperties(candidate, count, null);
        VkQueueFamilyProperties.Buffer families = VkQueueFamilyProperties.malloc(count.get(0), stack);
        VK12.vkGetPhysicalDeviceQueueFamilyProperties(candidate, count, families);
        IntBuffer present = stack.ints(1);
        for (int i = 0; i < families.capacity(); i++) {
            if (surface != 0) KHRSurface.vkGetPhysicalDeviceSurfaceSupportKHR(candidate, i, surface, present);
            if ((families.get(i).queueFlags() & VK12.VK_QUEUE_GRAPHICS_BIT) != 0 && present.get(0) != 0) return i;
        }
        return -1;
    }

    private static Set<String> extensions(VkPhysicalDevice candidate) {
        Set<String> names = new HashSet<>();
        try (MemoryStack stack = MemoryStack.stackPush()) {
            IntBuffer count = stack.mallocInt(1);
            check(VK12.vkEnumerateDeviceExtensionProperties(candidate, (String) null, count, null), "list device extensions");
            try (VkExtensionProperties.Buffer list = VkExtensionProperties.malloc(count.get(0))) {
                check(VK12.vkEnumerateDeviceExtensionProperties(candidate, (String) null, count, list), "list device extensions");
                for (int i = 0; i < count.get(0); i++) names.add(list.get(i).extensionNameString());
            }
        }
        return names;
    }

    private static void createDevice(MemoryStack stack) {
        Set<String> available = extensions(physicalDevice);
        VkPhysicalDeviceDriverProperties driver = VkPhysicalDeviceDriverProperties.calloc(stack).sType$Default();
        VkPhysicalDeviceProperties2 properties2 = VkPhysicalDeviceProperties2.calloc(stack).sType$Default().pNext(driver);
        VK12.vkGetPhysicalDeviceProperties2(physicalDevice, properties2);
        VkPhysicalDeviceProperties properties = properties2.properties();
        VkPhysicalDeviceLimits limits = properties.limits();
        deviceName = properties.deviceNameString();
        vendorId = properties.vendorID();
        vendorName = switch (vendorId) {
            case 0x10DE -> "NVIDIA Corporation";
            case 0x1002 -> "ATI Technologies Inc.";
            case 0x8086 -> "Intel";
            case 0x106B -> "Apple";
            default -> "Vulkan";
        };
        driverInfo = "Vulkan " + VK12.VK_API_VERSION_MAJOR(properties.apiVersion()) + "." + VK12.VK_API_VERSION_MINOR(properties.apiVersion());
        integrated = properties.deviceType() != VK12.VK_PHYSICAL_DEVICE_TYPE_DISCRETE_GPU;
        maxPointSize = limits.pointSizeRange(1);
        timestampPeriod = limits.timestampPeriod();
        maxAnisotropy = limits.maxSamplerAnisotropy();
        minUniformAlignment = (int) limits.minUniformBufferOffsetAlignment();
        minTexelAlignment = (int) limits.minTexelBufferOffsetAlignment();
        minStorageAlignment = (int) limits.minStorageBufferOffsetAlignment();
        maxTextureSize = limits.maxImageDimension2D();
        maxColorAttachments = Math.min(8, limits.maxColorAttachments());
        maxVertexAttributes = limits.maxVertexInputAttributes();

        // Query and enable use one chain: unsupported bits come back as 0 and unwanted ones are cleared.
        VkPhysicalDeviceVulkan11Features features11 = VkPhysicalDeviceVulkan11Features.calloc(stack).sType$Default();
        VkPhysicalDeviceVulkan12Features features12 = VkPhysicalDeviceVulkan12Features.calloc(stack).sType$Default();
        VkPhysicalDeviceDynamicRenderingFeaturesKHR rendering = VkPhysicalDeviceDynamicRenderingFeaturesKHR.calloc(stack).sType$Default();
        VkPhysicalDeviceSynchronization2FeaturesKHR sync2 = VkPhysicalDeviceSynchronization2FeaturesKHR.calloc(stack).sType$Default();
        VkPhysicalDeviceExtendedDynamicStateFeaturesEXT dynamic1 = VkPhysicalDeviceExtendedDynamicStateFeaturesEXT.calloc(stack).sType$Default();
        VkPhysicalDeviceFeatures2 features = VkPhysicalDeviceFeatures2.calloc(stack).sType$Default()
            .pNext(features11).pNext(features12).pNext(rendering).pNext(sync2).pNext(dynamic1);
        Set<String> enabled = new HashSet<>(Set.of("VK_KHR_dynamic_rendering", "VK_KHR_synchronization2", "VK_EXT_extended_dynamic_state"));
        if (surface != 0) enabled.add("VK_KHR_swapchain");
        VkPhysicalDeviceVertexAttributeDivisorFeaturesEXT divisor = VkPhysicalDeviceVertexAttributeDivisorFeaturesEXT.calloc(stack).sType$Default();
        if (available.contains("VK_EXT_vertex_attribute_divisor")) {
            enabled.add("VK_EXT_vertex_attribute_divisor");
            features.pNext(divisor);
        }
        VkPhysicalDeviceIndexTypeUint8FeaturesEXT uint8 = VkPhysicalDeviceIndexTypeUint8FeaturesEXT.calloc(stack).sType$Default();
        if (available.contains("VK_EXT_index_type_uint8")) {
            enabled.add("VK_EXT_index_type_uint8");
            features.pNext(uint8);
        }
        VkPhysicalDeviceMultiDrawFeaturesEXT multi = VkPhysicalDeviceMultiDrawFeaturesEXT.calloc(stack).sType$Default();
        if (available.contains("VK_EXT_multi_draw")) {
            enabled.add("VK_EXT_multi_draw");
            features.pNext(multi);
        }
        VkPhysicalDevicePortabilitySubsetFeaturesKHR portability = VkPhysicalDevicePortabilitySubsetFeaturesKHR.calloc(stack).sType$Default();
        moltenVk = available.contains("VK_KHR_portability_subset");
        if (moltenVk) {
            enabled.add("VK_KHR_portability_subset");
            features.pNext(portability);
        }
        for (String optional : new String[]{"VK_KHR_push_descriptor", "VK_EXT_metal_objects", "VK_KHR_external_memory_win32", "VK_KHR_external_semaphore_win32"}) {
            if (available.contains(optional)) enabled.add(optional);
        }
        // Mesa's Intel driver starts each push by copying the previous one, which it reads back from uncached GPU memory.
        pushDescriptors = enabled.contains("VK_KHR_push_descriptor") && driver.driverID() != VK12.VK_DRIVER_ID_INTEL_OPEN_SOURCE_MESA && !Boolean.getBoolean("polydium.vulkan.descriptorSets");
        VK12.vkGetPhysicalDeviceFeatures2(physicalDevice, features);
        if (!rendering.dynamicRendering() || !sync2.synchronization2() || !dynamic1.extendedDynamicState() || !features12.timelineSemaphore()) {
            throw new IllegalStateException("Vulkan unavailable: " + deviceName + " lacks a required feature");
        }
        VkPhysicalDeviceFeatures core = features.features();
        wideLines = core.wideLines();
        maxLineWidth = wideLines ? limits.lineWidthRange(1) : 1f;
        logicOp = core.logicOp();
        fillModeNonSolid = core.fillModeNonSolid();
        multiDraw = multi.multiDraw();
        // Slow on Intel, and MoltenVK issues them one by one anyway.
        indirectDraws = core.multiDrawIndirect() && vendorId != 0x8086 && !moltenVk;
        geometryShader = core.geometryShader();
        clipDistance = core.shaderClipDistance();
        occlusionQueryPrecise = core.occlusionQueryPrecise();
        independentBlend = core.independentBlend();
        instanceDivisor = divisor.vertexAttributeInstanceRateDivisor();
        indexUint8 = uint8.indexTypeUint8();
        triangleFans = !moltenVk || portability.triangleFans();
        // GL mods do not rely on robust access and it costs bounds checks on every fetch.
        core.robustBufferAccess(false);
        core.sparseBinding(false);
        features12.bufferDeviceAddressCaptureReplay(false).bufferDeviceAddressMultiDevice(false);
        features11.protectedMemory(false);

        VkDeviceQueueCreateInfo.Buffer queues = VkDeviceQueueCreateInfo.calloc(1, stack).sType$Default()
            .queueFamilyIndex(queueFamily).pQueuePriorities(stack.floats(1f));
        VkDeviceCreateInfo info = VkDeviceCreateInfo.calloc(stack).sType$Default().pNext(features.address())
            .pQueueCreateInfos(queues).ppEnabledExtensionNames(strings(stack, enabled));
        PointerBuffer handle = stack.mallocPointer(1);
        check(VK12.vkCreateDevice(physicalDevice, info, null, handle), "create the device");
        device = new VkDevice(handle.get(0), physicalDevice, info);
        VK12.vkGetDeviceQueue(device, queueFamily, 0, handle);
        queue = new VkQueue(handle.get(0), device);
    }

    private static void createAllocator(MemoryStack stack) {
        VmaVulkanFunctions functions = VmaVulkanFunctions.calloc(stack).set(instance, device);
        PointerBuffer handle = stack.mallocPointer(1);
        check(Vma.vmaCreateAllocator(VmaAllocatorCreateInfo.calloc(stack).instance(instance).physicalDevice(physicalDevice).device(device)
            .vulkanApiVersion(VK12.VK_API_VERSION_1_2).preferredLargeHeapBlockSize(64L << 20).pVulkanFunctions(functions), handle), "create the allocator");
        vma = handle.get(0);
        Memory.init();
    }

    public static void destroy() {
        if (device == null) return;
        VK12.vkDeviceWaitIdle(device);
        GlDraw.destroy();
        GlPrograms.destroy();
        Swapchain.destroy();
        Frames.destroy();
        Ring.destroy();
        Vma.vmaDestroyAllocator(vma);
        VK12.vkDestroyDevice(device, null);
        if (surface != 0) KHRSurface.vkDestroySurfaceKHR(instance, surface, null);
        destroyInstance();
    }

    /**
     * Lets go of the window. The device stays until the process exits, because the game and its mods never delete all of
     * their objects and a device must not be destroyed before them.
     * shortcut: a second window in the same process is not supported, delete every live object here if a mod needs one.
     */
    public static void closeWindow() {
        if (device == null) return;
        VK12.vkDeviceWaitIdle(device);
        GlDraw.destroy();
        Swapchain.destroy();
        if (surface != 0) KHRSurface.vkDestroySurfaceKHR(instance, surface, null);
        surface = 0;
    }

    private static void destroyInstance() {
        if (messenger != 0) EXTDebugUtils.vkDestroyDebugUtilsMessengerEXT(instance, messenger, null);
        if (instance != null) VK12.vkDestroyInstance(instance, null);
        if (messengerCallback != null) messengerCallback.free();
        messengerCallback = null;
        device = null;
        physicalDevice = null;
        instance = null;
        surface = messenger = 0;
    }

    /** Throws with the VkResult name when {@code result} is an error. */
    public static void check(int result, String action) {
        if (result < 0) throw new IllegalStateException("Vulkan could not " + action + ": " + resultName(result));
    }

    private static String resultName(int result) {
        return switch (result) {
            case -1 -> "out of host memory";
            case -2 -> "out of device memory";
            case -3 -> "initialization failed";
            case -4 -> "device lost";
            case -5 -> "memory map failed";
            case -6 -> "layer not present";
            case -7 -> "extension not present";
            case -8 -> "feature not present";
            case -9 -> "incompatible driver";
            case -11 -> "format not supported";
            case -1000000000 -> "surface lost";
            case -1000001004 -> "swapchain out of date";
            default -> "error " + result;
        };
    }

    private static PointerBuffer strings(MemoryStack stack, Set<String> values) {
        PointerBuffer out = stack.mallocPointer(values.size());
        int i = 0;
        for (String value : values) out.put(i++, memAddress(stack.UTF8(value)));
        return out;
    }

    /** Whether a device here can run the renderer. Logs the reason when not. */
    public static boolean supported() {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            createInstance(stack, 0);
            pickDevice(stack);
            VkPhysicalDeviceProperties properties = VkPhysicalDeviceProperties.malloc(stack);
            VK12.vkGetPhysicalDeviceProperties(physicalDevice, properties);
            if (properties.deviceType() == VK12.VK_PHYSICAL_DEVICE_TYPE_INTEGRATED_GPU) {
                String faster = Gpus.fasterOnOpenGl(properties.vendorID(), properties.deviceID(), skippedDiscrete);
                if (faster != null) throw new IllegalStateException(faster + " has no usable Vulkan driver");
            }
            createDevice(stack);
            return true;
        } catch (RuntimeException | LinkageError e) {
            LOGGER.warn("Staying on OpenGL: {}", e.toString());
            return false;
        } finally {
            if (device != null) VK12.vkDestroyDevice(device, null);
            destroyInstance();
        }
    }
}

package org.jenroth.engine.graphics.renderer;

import static org.lwjgl.system.MemoryStack.stackPush;
import static org.lwjgl.system.MemoryUtil.memCopy;
import static org.lwjgl.system.MemoryUtil.memUTF8;
import static org.lwjgl.vulkan.KHRAccelerationStructure.VK_KHR_ACCELERATION_STRUCTURE_EXTENSION_NAME;
import static org.lwjgl.vulkan.KHRDeferredHostOperations.VK_KHR_DEFERRED_HOST_OPERATIONS_EXTENSION_NAME;
import static org.lwjgl.vulkan.KHRRayQuery.VK_KHR_RAY_QUERY_EXTENSION_NAME;
import static org.lwjgl.vulkan.KHRSwapchain.VK_KHR_SWAPCHAIN_EXTENSION_NAME;
import static org.lwjgl.vulkan.VK10.*;
import static org.lwjgl.vulkan.VK11.VK_API_VERSION_1_1;
import static org.lwjgl.vulkan.VK11.vkGetPhysicalDeviceFeatures2;
import static org.lwjgl.vulkan.VK11.vkGetPhysicalDeviceProperties2;
import static org.lwjgl.vulkan.VK12.VK_API_VERSION_1_2;
import static org.lwjgl.vulkan.VK12.VK_MEMORY_ALLOCATE_DEVICE_ADDRESS_BIT;
import static org.lwjgl.vulkan.VK12.vkGetBufferDeviceAddress;
import static org.jenroth.engine.EngineGlobals.platform;
import static org.jenroth.engine.graphics.renderer.VulkanCheck.vkCheck;
import static org.jenroth.library.logger.Logger.mmInfo;
import static org.jenroth.library.logger.Logger.mmWarning;

import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.LongBuffer;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.vulkan.VK;
import org.lwjgl.vulkan.VkApplicationInfo;
import org.lwjgl.vulkan.VkBufferCopy;
import org.lwjgl.vulkan.VkBufferCreateInfo;
import org.lwjgl.vulkan.VkBufferDeviceAddressInfo;
import org.lwjgl.vulkan.VkBufferImageCopy;
import org.lwjgl.vulkan.VkCommandBuffer;
import org.lwjgl.vulkan.VkCommandBufferAllocateInfo;
import org.lwjgl.vulkan.VkCommandBufferBeginInfo;
import org.lwjgl.vulkan.VkDevice;
import org.lwjgl.vulkan.VkDeviceCreateInfo;
import org.lwjgl.vulkan.VkDeviceQueueCreateInfo;
import org.lwjgl.vulkan.VkExtensionProperties;
import org.lwjgl.vulkan.VkImageBlit;
import org.lwjgl.vulkan.VkImageCreateInfo;
import org.lwjgl.vulkan.VkImageMemoryBarrier;
import org.lwjgl.vulkan.VkImageViewCreateInfo;
import org.lwjgl.vulkan.VkInstance;
import org.lwjgl.vulkan.VkInstanceCreateInfo;
import org.lwjgl.vulkan.VkLayerProperties;
import org.lwjgl.vulkan.VkMemoryAllocateFlagsInfo;
import org.lwjgl.vulkan.VkMemoryAllocateInfo;
import org.lwjgl.vulkan.VkMemoryRequirements;
import org.lwjgl.vulkan.VkPhysicalDevice;
import org.lwjgl.vulkan.VkPhysicalDeviceAccelerationStructureFeaturesKHR;
import org.lwjgl.vulkan.VkPhysicalDeviceAccelerationStructurePropertiesKHR;
import org.lwjgl.vulkan.VkPhysicalDeviceFeatures;
import org.lwjgl.vulkan.VkPhysicalDeviceFeatures2;
import org.lwjgl.vulkan.VkPhysicalDeviceMemoryProperties;
import org.lwjgl.vulkan.VkPhysicalDeviceProperties;
import org.lwjgl.vulkan.VkPhysicalDeviceProperties2;
import org.lwjgl.vulkan.VkPhysicalDeviceRayQueryFeaturesKHR;
import org.lwjgl.vulkan.VkPhysicalDeviceVulkan12Features;
import org.lwjgl.vulkan.VkQueue;
import org.lwjgl.vulkan.VkQueueFamilyProperties;
import org.lwjgl.vulkan.VkSamplerCreateInfo;
import org.lwjgl.vulkan.VkSubmitInfo;
import org.lwjgl.vulkan.VkCommandPoolCreateInfo;
import org.lwjgl.vulkan.KHRSurface;
import org.jenroth.library.image.RgbaImage;
import org.jenroth.utility.OeException;

/**
 * Owns the Vulkan instance, surface, physical/logical device, queues, command pool, samplers, and allocation helpers.
 */
final class VulkanContext implements AutoCloseable {
    static final class AllocatedBuffer {
        final long buffer;
        final long memory;
        final long size;
        final long mappedAddress;

        AllocatedBuffer(long buffer, long memory, long size, long mappedAddress) {
            this.buffer = buffer;
            this.memory = memory;
            this.size = size;
            this.mappedAddress = mappedAddress;
        }

        long buffer() {
            return buffer;
        }

        long memory() {
            return memory;
        }

        long size() {
            return size;
        }

        long mappedAddress() {
            return mappedAddress;
        }
    }

    static final class AllocatedImage {
        final long image;
        final long memory;
        final long view;
        final int width;
        final int height;
        final int layers;
        final int mipLevels;
        final int format;
        int layout;

        AllocatedImage(long image, long memory, long view, int width, int height, int layers, int mipLevels,
                int format, int layout) {
            this.image = image;
            this.memory = memory;
            this.view = view;
            this.width = width;
            this.height = height;
            this.layers = layers;
            this.mipLevels = mipLevels;
            this.format = format;
            this.layout = layout;
        }
    }

    private final long sdlWindow;
    private VkInstance instance;
    private long surface = VK_NULL_HANDLE;
    private VkPhysicalDevice physicalDevice;
    private VkDevice device;
    private int graphicsQueueFamily = -1;
    private int presentQueueFamily = -1;
    private VkQueue graphicsQueue;
    private VkQueue presentQueue;
    private long commandPool = VK_NULL_HANDLE;
    private VkPhysicalDeviceMemoryProperties memoryProperties;
    private long minUniformBufferOffsetAlignment = 256;
    private boolean fillModeNonSolid = false;
    private boolean samplerAnisotropy = false;
    private float maxSamplerAnisotropy = 1.0f;
    private int instanceApiVersion = VK_API_VERSION_1_1;
    private boolean supportsRayTracing = false;
    private int minScratchOffsetAlignment = 256;
    private String deviceName = "";

    private long linearRepeatSampler = VK_NULL_HANDLE;
    private long nearestRepeatSampler = VK_NULL_HANDLE;
    private long linearClampSampler = VK_NULL_HANDLE;
    private long nearestClampSampler = VK_NULL_HANDLE;

    private AllocatedImage dummyWhite2D;
    private AllocatedImage dummyArray2D;

    VulkanContext(long sdlWindow) {
        this.sdlWindow = sdlWindow;
        createInstance();
        createSurface();
        pickPhysicalDevice();
        createLogicalDevice();
        createCommandPool();
        createSamplers();
        dummyWhite2D = createTexture2D(RgbaImage.solid(new org.jenroth.library.color.Color(255, 255, 255, 255), 1, 1));
        dummyArray2D = createTexture2DArray(1, 1, 1);
        uploadTexture2DArrayLayer(dummyArray2D, 0,
                RgbaImage.solid(new org.jenroth.library.color.Color(255, 255, 255, 255), 1, 1));
        finishTexture2DArray(dummyArray2D);
    }

    @Override
    public void close() {
        if (device != null) {
            vkDeviceWaitIdle(device);
            destroyImage(dummyWhite2D);
            destroyImage(dummyArray2D);
            if (linearRepeatSampler != VK_NULL_HANDLE)
                vkDestroySampler(device, linearRepeatSampler, null);
            if (nearestRepeatSampler != VK_NULL_HANDLE)
                vkDestroySampler(device, nearestRepeatSampler, null);
            if (linearClampSampler != VK_NULL_HANDLE)
                vkDestroySampler(device, linearClampSampler, null);
            if (nearestClampSampler != VK_NULL_HANDLE)
                vkDestroySampler(device, nearestClampSampler, null);
            if (commandPool != VK_NULL_HANDLE)
                vkDestroyCommandPool(device, commandPool, null);
            vkDestroyDevice(device, null);
            device = null;
        }
        if (memoryProperties != null) {
            memoryProperties.free();
            memoryProperties = null;
        }
        if (surface != VK_NULL_HANDLE && instance != null) {
            platform.destroyVulkanSurface(instance.address(), surface);
            surface = VK_NULL_HANDLE;
        }
        if (instance != null) {
            vkDestroyInstance(instance, null);
            instance = null;
        }
    }

    VkInstance instance() {
        return instance;
    }

    long surface() {
        return surface;
    }

    VkPhysicalDevice physicalDevice() {
        return physicalDevice;
    }

    VkDevice device() {
        return device;
    }

    int graphicsQueueFamily() {
        return graphicsQueueFamily;
    }

    int presentQueueFamily() {
        return presentQueueFamily;
    }

    VkQueue graphicsQueue() {
        return graphicsQueue;
    }

    VkQueue presentQueue() {
        return presentQueue;
    }

    long commandPool() {
        return commandPool;
    }

    long minUniformBufferOffsetAlignment() {
        return minUniformBufferOffsetAlignment;
    }

    boolean supportsFillModeNonSolid() {
        return fillModeNonSolid;
    }

    boolean supportsRayTracing() {
        return supportsRayTracing;
    }

    int minScratchOffsetAlignment() {
        return minScratchOffsetAlignment;
    }

    String deviceName() {
        return deviceName;
    }

    long linearRepeatSampler() {
        return linearRepeatSampler;
    }

    long nearestRepeatSampler() {
        return nearestRepeatSampler;
    }

    long linearClampSampler() {
        return linearClampSampler;
    }

    long nearestClampSampler() {
        return nearestClampSampler;
    }

    AllocatedImage dummyWhite2D() {
        return dummyWhite2D;
    }

    AllocatedImage dummyArray2D() {
        return dummyArray2D;
    }

    private void createInstance() {
        try (MemoryStack stack = stackPush()) {
            List<String> extNames = platform.vulkanInstanceExtensions();
            if (extNames.isEmpty())
                throw new OeException("Platform returned no Vulkan instance extensions");
            PointerBuffer sdlExtensions = stack.mallocPointer(extNames.size());
            for (int i = 0; i < extNames.size(); i++)
                sdlExtensions.put(i, stack.UTF8(extNames.get(i)));

            instanceApiVersion = VK.getInstanceVersionSupported() >= VK_API_VERSION_1_2
                    ? VK_API_VERSION_1_2 : VK_API_VERSION_1_1;

            VkApplicationInfo appInfo = VkApplicationInfo.calloc(stack)
                    .sType$Default()
                    .pApplicationName(stack.UTF8("Jenroth"))
                    .applicationVersion(VK_MAKE_VERSION(0, 1, 0))
                    .pEngineName(stack.UTF8("Jenroth"))
                    .engineVersion(VK_MAKE_VERSION(0, 1, 0))
                    .apiVersion(instanceApiVersion);

            PointerBuffer enabledLayers = null;
            if (Boolean.getBoolean("oe.vk.validation") && hasLayer("VK_LAYER_KHRONOS_validation")) {
                enabledLayers = stack.mallocPointer(1);
                enabledLayers.put(0, stack.UTF8("VK_LAYER_KHRONOS_validation"));
                mmInfo("Vulkan validation layer enabled.");
            }

            VkInstanceCreateInfo createInfo = VkInstanceCreateInfo.calloc(stack)
                    .sType$Default()
                    .pApplicationInfo(appInfo)
                    .ppEnabledExtensionNames(sdlExtensions)
                    .ppEnabledLayerNames(enabledLayers);

            PointerBuffer pInstance = stack.mallocPointer(1);
            vkCheck(vkCreateInstance(createInfo, null, pInstance), "vkCreateInstance");
            instance = new VkInstance(pInstance.get(0), createInfo);
        }
    }

    private static boolean hasLayer(String name) {
        try (MemoryStack stack = stackPush()) {
            IntBuffer count = stack.mallocInt(1);
            if (vkEnumerateInstanceLayerProperties(count, null) != VK_SUCCESS || count.get(0) == 0)
                return false;
            VkLayerProperties.Buffer layers = VkLayerProperties.calloc(count.get(0), stack);
            if (vkEnumerateInstanceLayerProperties(count, layers) != VK_SUCCESS)
                return false;
            for (int i = 0; i < count.get(0); i++) {
                if (name.equals(layers.get(i).layerNameString()))
                    return true;
            }
            return false;
        }
    }

    private void createSurface() {
        surface = platform.createVulkanSurface(sdlWindow, instance.address());
        if (surface == VK_NULL_HANDLE)
            throw new OeException("Failed to create Vulkan surface");
    }

    private void pickPhysicalDevice() {
        try (MemoryStack stack = stackPush()) {
            IntBuffer count = stack.mallocInt(1);
            vkCheck(vkEnumeratePhysicalDevices(instance, count, null), "vkEnumeratePhysicalDevices");
            if (count.get(0) == 0)
                throw new OeException("No Vulkan-capable GPU found");

            PointerBuffer devices = stack.mallocPointer(count.get(0));
            vkCheck(vkEnumeratePhysicalDevices(instance, count, devices), "vkEnumeratePhysicalDevices");

            int bestScore = -1;
            VkPhysicalDevice bestDevice = null;
            int bestGraphics = -1;
            int bestPresent = -1;
            String bestName = "";
            long bestUboAlign = 256;
            boolean bestNonSolid = false;
            boolean bestAnisotropy = false;
            float bestMaxAnisotropy = 1.0f;
            boolean bestSupportsRt = false;
            int bestScratchAlign = 256;

            for (int i = 0; i < count.get(0); i++) {
                VkPhysicalDevice candidate = new VkPhysicalDevice(devices.get(i), instance);
                int[] families = findQueueFamilies(candidate);
                Set<String> exts = deviceExtensions(candidate);
                if (families[0] < 0 || families[1] < 0 || !exts.contains(VK_KHR_SWAPCHAIN_EXTENSION_NAME))
                    continue;

                VkPhysicalDeviceProperties props = VkPhysicalDeviceProperties.calloc(stack);
                vkGetPhysicalDeviceProperties(candidate, props);
                VkPhysicalDeviceFeatures feats = VkPhysicalDeviceFeatures.calloc(stack);
                vkGetPhysicalDeviceFeatures(candidate, feats);

                int score = switch (props.deviceType()) {
                    case VK_PHYSICAL_DEVICE_TYPE_DISCRETE_GPU -> 1000;
                    case VK_PHYSICAL_DEVICE_TYPE_INTEGRATED_GPU -> 500;
                    case VK_PHYSICAL_DEVICE_TYPE_VIRTUAL_GPU -> 200;
                    default -> 100;
                };
                if (score > bestScore) {
                    boolean candidateRt = false;
                    int candidateScratchAlign = 256;
                    if (instanceApiVersion >= VK_API_VERSION_1_2
                            && props.apiVersion() >= VK_API_VERSION_1_2
                            && exts.contains(VK_KHR_ACCELERATION_STRUCTURE_EXTENSION_NAME)
                            && exts.contains(VK_KHR_RAY_QUERY_EXTENSION_NAME)
                            && exts.contains(VK_KHR_DEFERRED_HOST_OPERATIONS_EXTENSION_NAME)) {
                        VkPhysicalDeviceRayQueryFeaturesKHR rqFeat =
                                VkPhysicalDeviceRayQueryFeaturesKHR.calloc(stack).sType$Default();
                        VkPhysicalDeviceAccelerationStructureFeaturesKHR asFeat =
                                VkPhysicalDeviceAccelerationStructureFeaturesKHR.calloc(stack).sType$Default()
                                        .pNext(rqFeat.address());
                        VkPhysicalDeviceVulkan12Features vk12Feat =
                                VkPhysicalDeviceVulkan12Features.calloc(stack).sType$Default()
                                        .pNext(asFeat.address());
                        VkPhysicalDeviceFeatures2 feats2 =
                                VkPhysicalDeviceFeatures2.calloc(stack).sType$Default()
                                        .pNext(vk12Feat.address());
                        vkGetPhysicalDeviceFeatures2(candidate, feats2);
                        if (vk12Feat.bufferDeviceAddress() && asFeat.accelerationStructure() && rqFeat.rayQuery()) {
                            candidateRt = true;
                            VkPhysicalDeviceAccelerationStructurePropertiesKHR asProps =
                                    VkPhysicalDeviceAccelerationStructurePropertiesKHR.calloc(stack).sType$Default();
                            VkPhysicalDeviceProperties2 props2 =
                                    VkPhysicalDeviceProperties2.calloc(stack).sType$Default()
                                            .pNext(asProps.address());
                            vkGetPhysicalDeviceProperties2(candidate, props2);
                            candidateScratchAlign = Math.max(1, asProps.minAccelerationStructureScratchOffsetAlignment());
                        }
                    }

                    bestScore = score;
                    bestDevice = candidate;
                    bestGraphics = families[0];
                    bestPresent = families[1];
                    bestName = props.deviceNameString();
                    bestUboAlign = Math.max(1L, props.limits().minUniformBufferOffsetAlignment());
                    bestNonSolid = feats.fillModeNonSolid();
                    bestAnisotropy = feats.samplerAnisotropy();
                    bestMaxAnisotropy = props.limits().maxSamplerAnisotropy();
                    bestSupportsRt = candidateRt;
                    bestScratchAlign = candidateScratchAlign;
                }
            }

            if (bestDevice == null)
                throw new OeException("No suitable Vulkan physical device found");

            physicalDevice = bestDevice;
            graphicsQueueFamily = bestGraphics;
            presentQueueFamily = bestPresent;
            deviceName = bestName;
            minUniformBufferOffsetAlignment = bestUboAlign;
            fillModeNonSolid = bestNonSolid;
            samplerAnisotropy = bestAnisotropy;
            maxSamplerAnisotropy = bestMaxAnisotropy;
            supportsRayTracing = bestSupportsRt;
            minScratchOffsetAlignment = bestScratchAlign;

            memoryProperties = VkPhysicalDeviceMemoryProperties.calloc();
            vkGetPhysicalDeviceMemoryProperties(physicalDevice, memoryProperties);

            mmInfo("Vulkan physical device: {}", deviceName);
        }
    }

    private int[] findQueueFamilies(VkPhysicalDevice device) {
        int graphics = -1;
        int present = -1;
        try (MemoryStack stack = stackPush()) {
            IntBuffer count = stack.mallocInt(1);
            vkGetPhysicalDeviceQueueFamilyProperties(device, count, null);
            VkQueueFamilyProperties.Buffer props = VkQueueFamilyProperties.calloc(count.get(0), stack);
            vkGetPhysicalDeviceQueueFamilyProperties(device, count, props);
            IntBuffer supported = stack.mallocInt(1);

            for (int i = 0; i < count.get(0); i++) {
                if ((props.get(i).queueFlags() & VK_QUEUE_GRAPHICS_BIT) != 0 && graphics < 0)
                    graphics = i;
                KHRSurface.vkGetPhysicalDeviceSurfaceSupportKHR(device, i, surface, supported);
                if (supported.get(0) == VK_TRUE && present < 0)
                    present = i;
                if (graphics >= 0 && present >= 0)
                    break;
            }
        }
        return new int[] {graphics, present};
    }

    private static Set<String> deviceExtensions(VkPhysicalDevice device) {
        try (MemoryStack stack = stackPush()) {
            IntBuffer count = stack.mallocInt(1);
            vkEnumerateDeviceExtensionProperties(device, (ByteBuffer) null, count, null);
            VkExtensionProperties.Buffer exts = VkExtensionProperties.calloc(count.get(0), stack);
            vkEnumerateDeviceExtensionProperties(device, (ByteBuffer) null, count, exts);
            Set<String> names = new HashSet<>();
            for (int i = 0; i < count.get(0); i++)
                names.add(exts.get(i).extensionNameString());
            return names;
        }
    }

    private void createLogicalDevice() {
        try (MemoryStack stack = stackPush()) {
            int uniqueCount = graphicsQueueFamily == presentQueueFamily ? 1 : 2;
            VkDeviceQueueCreateInfo.Buffer queueInfos = VkDeviceQueueCreateInfo.calloc(uniqueCount, stack);
            queueInfos.get(0)
                    .sType$Default()
                    .queueFamilyIndex(graphicsQueueFamily)
                    .pQueuePriorities(stack.floats(1.0f));
            if (uniqueCount == 2) {
                queueInfos.get(1)
                        .sType$Default()
                        .queueFamilyIndex(presentQueueFamily)
                        .pQueuePriorities(stack.floats(1.0f));
            }

            VkPhysicalDeviceFeatures features = VkPhysicalDeviceFeatures.calloc(stack);
            features.fillModeNonSolid(fillModeNonSolid);
            features.samplerAnisotropy(samplerAnisotropy);

            PointerBuffer extensions;
            VkDeviceCreateInfo createInfo = VkDeviceCreateInfo.calloc(stack)
                    .sType$Default()
                    .pQueueCreateInfos(queueInfos)
                    .pEnabledFeatures(features);

            if (supportsRayTracing) {
                extensions = stack.pointers(
                        stack.UTF8(VK_KHR_SWAPCHAIN_EXTENSION_NAME),
                        stack.UTF8(VK_KHR_ACCELERATION_STRUCTURE_EXTENSION_NAME),
                        stack.UTF8(VK_KHR_RAY_QUERY_EXTENSION_NAME),
                        stack.UTF8(VK_KHR_DEFERRED_HOST_OPERATIONS_EXTENSION_NAME));

                VkPhysicalDeviceRayQueryFeaturesKHR rqFeat =
                        VkPhysicalDeviceRayQueryFeaturesKHR.calloc(stack).sType$Default().rayQuery(true);
                VkPhysicalDeviceAccelerationStructureFeaturesKHR asFeat =
                        VkPhysicalDeviceAccelerationStructureFeaturesKHR.calloc(stack).sType$Default()
                                .accelerationStructure(true)
                                .pNext(rqFeat.address());
                VkPhysicalDeviceVulkan12Features vk12Feat =
                        VkPhysicalDeviceVulkan12Features.calloc(stack).sType$Default()
                                .bufferDeviceAddress(true)
                                .pNext(asFeat.address());
                createInfo.pNext(vk12Feat.address());
                mmInfo("Vulkan hardware ray tracing supported (VK_KHR_ray_query, scratchAlign={}).",
                        minScratchOffsetAlignment);
            } else {
                extensions = stack.pointers(stack.UTF8(VK_KHR_SWAPCHAIN_EXTENSION_NAME));
            }
            createInfo.ppEnabledExtensionNames(extensions);

            PointerBuffer pDevice = stack.mallocPointer(1);
            vkCheck(vkCreateDevice(physicalDevice, createInfo, null, pDevice), "vkCreateDevice");
            device = new VkDevice(pDevice.get(0), physicalDevice, createInfo);

            PointerBuffer pQueue = stack.mallocPointer(1);
            vkGetDeviceQueue(device, graphicsQueueFamily, 0, pQueue);
            graphicsQueue = new VkQueue(pQueue.get(0), device);
            vkGetDeviceQueue(device, presentQueueFamily, 0, pQueue);
            presentQueue = new VkQueue(pQueue.get(0), device);
        }
    }

    private void createCommandPool() {
        try (MemoryStack stack = stackPush()) {
            VkCommandPoolCreateInfo info = VkCommandPoolCreateInfo.calloc(stack)
                    .sType$Default()
                    .queueFamilyIndex(graphicsQueueFamily)
                    .flags(VK_COMMAND_POOL_CREATE_RESET_COMMAND_BUFFER_BIT);
            LongBuffer pPool = stack.mallocLong(1);
            vkCheck(vkCreateCommandPool(device, info, null, pPool), "vkCreateCommandPool");
            commandPool = pPool.get(0);
        }
    }

    private void createSamplers() {
        linearRepeatSampler = createSampler(VK_FILTER_LINEAR, VK_SAMPLER_ADDRESS_MODE_REPEAT);
        nearestRepeatSampler = createSampler(VK_FILTER_NEAREST, VK_SAMPLER_ADDRESS_MODE_REPEAT);
        linearClampSampler = createSampler(VK_FILTER_LINEAR, VK_SAMPLER_ADDRESS_MODE_CLAMP_TO_EDGE);
        nearestClampSampler = createSampler(VK_FILTER_NEAREST, VK_SAMPLER_ADDRESS_MODE_CLAMP_TO_EDGE);
    }

    private long createSampler(int filter, int addressMode) {
        try (MemoryStack stack = stackPush()) {
            VkSamplerCreateInfo info = VkSamplerCreateInfo.calloc(stack)
                    .sType$Default()
                    .magFilter(filter)
                    .minFilter(filter)
                    .mipmapMode(VK_SAMPLER_MIPMAP_MODE_LINEAR)
                    .addressModeU(addressMode)
                    .addressModeV(addressMode)
                    .addressModeW(addressMode)
                    .maxLod(VK_LOD_CLAMP_NONE);
            if (filter == VK_FILTER_LINEAR && samplerAnisotropy) {
                info.anisotropyEnable(true).maxAnisotropy(Math.min(8.0f, maxSamplerAnisotropy));
            }
            LongBuffer pSampler = stack.mallocLong(1);
            vkCheck(vkCreateSampler(device, info, null, pSampler), "vkCreateSampler");
            return pSampler.get(0);
        }
    }

    int findMemoryType(int typeFilter, int properties) {
        for (int i = 0; i < memoryProperties.memoryTypeCount(); i++) {
            if ((typeFilter & (1 << i)) != 0
                    && (memoryProperties.memoryTypes(i).propertyFlags() & properties) == properties) {
                return i;
            }
        }
        throw new OeException("Failed to find suitable Vulkan memory type (filter={}, props={})",
                typeFilter, properties);
    }

    AllocatedBuffer createBuffer(long size, int usage, int memoryProperties, boolean persistentMap) {
        return createBuffer(size, usage, memoryProperties, persistentMap, false);
    }

    AllocatedBuffer createBuffer(long size, int usage, int memoryProperties, boolean persistentMap,
            boolean deviceAddress) {
        try (MemoryStack stack = stackPush()) {
            VkBufferCreateInfo info = VkBufferCreateInfo.calloc(stack)
                    .sType$Default()
                    .size(size)
                    .usage(usage)
                    .sharingMode(VK_SHARING_MODE_EXCLUSIVE);
            LongBuffer pBuffer = stack.mallocLong(1);
            vkCheck(vkCreateBuffer(device, info, null, pBuffer), "vkCreateBuffer");
            long buffer = pBuffer.get(0);

            VkMemoryRequirements req = VkMemoryRequirements.calloc(stack);
            vkGetBufferMemoryRequirements(device, buffer, req);

            VkMemoryAllocateInfo alloc = VkMemoryAllocateInfo.calloc(stack)
                    .sType$Default()
                    .allocationSize(req.size())
                    .memoryTypeIndex(findMemoryType(req.memoryTypeBits(), memoryProperties));
            if (deviceAddress) {
                VkMemoryAllocateFlagsInfo flagsInfo = VkMemoryAllocateFlagsInfo.calloc(stack)
                        .sType$Default()
                        .flags(VK_MEMORY_ALLOCATE_DEVICE_ADDRESS_BIT);
                alloc.pNext(flagsInfo.address());
            }
            LongBuffer pMemory = stack.mallocLong(1);
            vkCheck(vkAllocateMemory(device, alloc, null, pMemory), "vkAllocateMemory");
            long memory = pMemory.get(0);
            vkCheck(vkBindBufferMemory(device, buffer, memory, 0), "vkBindBufferMemory");

            long mapped = 0;
            if (persistentMap) {
                PointerBuffer pData = stack.mallocPointer(1);
                vkCheck(vkMapMemory(device, memory, 0, size, 0, pData), "vkMapMemory");
                mapped = pData.get(0);
            }
            return new AllocatedBuffer(buffer, memory, size, mapped);
        }
    }

    long getBufferDeviceAddress(long buffer) {
        try (MemoryStack stack = stackPush()) {
            VkBufferDeviceAddressInfo info = VkBufferDeviceAddressInfo.calloc(stack)
                    .sType$Default()
                    .buffer(buffer);
            return vkGetBufferDeviceAddress(device, info);
        }
    }

    AllocatedBuffer createDeviceLocalBuffer(ByteBuffer data, int usage) {
        long size = Math.max(4L, data.remaining());
        AllocatedBuffer staging = createBuffer(size, VK_BUFFER_USAGE_TRANSFER_SRC_BIT,
                VK_MEMORY_PROPERTY_HOST_VISIBLE_BIT | VK_MEMORY_PROPERTY_HOST_COHERENT_BIT, true);
        AllocatedBuffer deviceBuf = createBuffer(size, usage | VK_BUFFER_USAGE_TRANSFER_DST_BIT,
                VK_MEMORY_PROPERTY_DEVICE_LOCAL_BIT, false);
        try {
            ByteBuffer dst = MemoryUtil.memByteBuffer(staging.mappedAddress, (int) size);
            if (data.hasRemaining()) {
                dst.put(data.duplicate());
            } else {
                dst.putInt(0);
            }
            VkCommandBuffer cmd = beginSingleTimeCommands();
            try (MemoryStack stack = stackPush()) {
                VkBufferCopy.Buffer copy = VkBufferCopy.calloc(1, stack)
                        .srcOffset(0)
                        .dstOffset(0)
                        .size(size);
                vkCmdCopyBuffer(cmd, staging.buffer, deviceBuf.buffer, copy);
            }
            endSingleTimeCommands(cmd);
            return deviceBuf;
        } finally {
            destroyBuffer(staging);
        }
    }

    void destroyBuffer(AllocatedBuffer buffer) {
        if (buffer == null)
            return;
        if (buffer.mappedAddress != 0)
            vkUnmapMemory(device, buffer.memory);
        vkDestroyBuffer(device, buffer.buffer, null);
        vkFreeMemory(device, buffer.memory, null);
    }

    AllocatedImage createImage(int width, int height, int layers, int mipLevels, int format, int usage, int aspect,
            int viewType) {
        try (MemoryStack stack = stackPush()) {
            VkImageCreateInfo info = VkImageCreateInfo.calloc(stack)
                    .sType$Default()
                    .imageType(VK_IMAGE_TYPE_2D)
                    .format(format)
                    .mipLevels(mipLevels)
                    .arrayLayers(layers)
                    .samples(VK_SAMPLE_COUNT_1_BIT)
                    .tiling(VK_IMAGE_TILING_OPTIMAL)
                    .usage(usage)
                    .sharingMode(VK_SHARING_MODE_EXCLUSIVE)
                    .initialLayout(VK_IMAGE_LAYOUT_UNDEFINED);
            info.extent().set(width, height, 1);

            LongBuffer pImage = stack.mallocLong(1);
            vkCheck(vkCreateImage(device, info, null, pImage), "vkCreateImage");
            long image = pImage.get(0);

            VkMemoryRequirements req = VkMemoryRequirements.calloc(stack);
            vkGetImageMemoryRequirements(device, image, req);

            VkMemoryAllocateInfo alloc = VkMemoryAllocateInfo.calloc(stack)
                    .sType$Default()
                    .allocationSize(req.size())
                    .memoryTypeIndex(findMemoryType(req.memoryTypeBits(), VK_MEMORY_PROPERTY_DEVICE_LOCAL_BIT));
            LongBuffer pMemory = stack.mallocLong(1);
            vkCheck(vkAllocateMemory(device, alloc, null, pMemory), "vkAllocateMemory");
            long memory = pMemory.get(0);
            vkCheck(vkBindImageMemory(device, image, memory, 0), "vkBindImageMemory");

            VkImageViewCreateInfo viewInfo = VkImageViewCreateInfo.calloc(stack)
                    .sType$Default()
                    .image(image)
                    .viewType(viewType)
                    .format(format);
            viewInfo.subresourceRange()
                    .aspectMask(aspect)
                    .baseMipLevel(0)
                    .levelCount(mipLevels)
                    .baseArrayLayer(0)
                    .layerCount(layers);

            LongBuffer pView = stack.mallocLong(1);
            vkCheck(vkCreateImageView(device, viewInfo, null, pView), "vkCreateImageView");
            return new AllocatedImage(image, memory, pView.get(0), width, height, layers, mipLevels, format,
                    VK_IMAGE_LAYOUT_UNDEFINED);
        }
    }

    void destroyImage(AllocatedImage img) {
        if (img == null)
            return;
        vkDestroyImageView(device, img.view, null);
        vkDestroyImage(device, img.image, null);
        vkFreeMemory(device, img.memory, null);
    }

    AllocatedImage createTexture2D(RgbaImage image) {
        AllocatedImage img = createImage(image.width(), image.height(), 1, 1, VK_FORMAT_R8G8B8A8_UNORM,
                VK_IMAGE_USAGE_TRANSFER_DST_BIT | VK_IMAGE_USAGE_SAMPLED_BIT,
                VK_IMAGE_ASPECT_COLOR_BIT, VK_IMAGE_VIEW_TYPE_2D);
        uploadPixels(img, 0, image.pixels(), image.width(), image.height());
        return img;
    }

    AllocatedImage createTexture2DArray(int width, int height, int layers) {
        int mipLevels = 1 + (int) Math.floor(Math.log(Math.max(width, height)) / Math.log(2));
        AllocatedImage img = createImage(width, height, layers, mipLevels, VK_FORMAT_R8G8B8A8_UNORM,
                VK_IMAGE_USAGE_TRANSFER_SRC_BIT | VK_IMAGE_USAGE_TRANSFER_DST_BIT | VK_IMAGE_USAGE_SAMPLED_BIT,
                VK_IMAGE_ASPECT_COLOR_BIT, VK_IMAGE_VIEW_TYPE_2D_ARRAY);
        VkCommandBuffer cmd = beginSingleTimeCommands();
        transitionImageLayout(cmd, img.image, img.format, VK_IMAGE_LAYOUT_UNDEFINED,
                VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL, 0, layers, 0, mipLevels, VK_IMAGE_ASPECT_COLOR_BIT);
        img.layout = VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL;
        endSingleTimeCommands(cmd);
        return img;
    }

    void uploadTexture2DArrayLayer(AllocatedImage img, int layer, RgbaImage image) {
        int width = img.width;
        int height = img.height;
        int pixelCount = width * height;
        long byteSize = (long) pixelCount * Integer.BYTES;
        AllocatedBuffer staging = createBuffer(byteSize, VK_BUFFER_USAGE_TRANSFER_SRC_BIT,
                VK_MEMORY_PROPERTY_HOST_VISIBLE_BIT | VK_MEMORY_PROPERTY_HOST_COHERENT_BIT, true);
        try {
            ByteBuffer dst = MemoryUtil.memByteBuffer(staging.mappedAddress, (int) byteSize);
            dst.asIntBuffer().put(image.pixels(), 0, pixelCount);

            VkCommandBuffer cmd = beginSingleTimeCommands();
            try (MemoryStack stack = stackPush()) {
                VkBufferImageCopy.Buffer region = VkBufferImageCopy.calloc(1, stack)
                        .bufferOffset(0)
                        .bufferRowLength(0)
                        .bufferImageHeight(0);
                region.imageSubresource()
                        .aspectMask(VK_IMAGE_ASPECT_COLOR_BIT)
                        .mipLevel(0)
                        .baseArrayLayer(layer)
                        .layerCount(1);
                region.imageOffset().set(0, 0, 0);
                region.imageExtent().set(width, height, 1);
                vkCmdCopyBufferToImage(cmd, staging.buffer, img.image, VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL, region);
            }
            endSingleTimeCommands(cmd);
        } finally {
            destroyBuffer(staging);
        }
    }

    void finishTexture2DArray(AllocatedImage img) {
        VkCommandBuffer cmd = beginSingleTimeCommands();
        int mipWidth = img.width;
        int mipHeight = img.height;
        try (MemoryStack stack = stackPush()) {
            VkImageBlit.Buffer blit = VkImageBlit.calloc(1, stack);
            for (int i = 1; i < img.mipLevels; i++) {
                transitionImageLayout(cmd, img.image, img.format, VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL,
                        VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL, 0, img.layers, i - 1, 1, VK_IMAGE_ASPECT_COLOR_BIT);

                int nextWidth = Math.max(1, mipWidth / 2);
                int nextHeight = Math.max(1, mipHeight / 2);
                blit.srcOffsets(0).set(0, 0, 0);
                blit.srcOffsets(1).set(mipWidth, mipHeight, 1);
                blit.srcSubresource()
                        .aspectMask(VK_IMAGE_ASPECT_COLOR_BIT)
                        .mipLevel(i - 1)
                        .baseArrayLayer(0)
                        .layerCount(img.layers);
                blit.dstOffsets(0).set(0, 0, 0);
                blit.dstOffsets(1).set(nextWidth, nextHeight, 1);
                blit.dstSubresource()
                        .aspectMask(VK_IMAGE_ASPECT_COLOR_BIT)
                        .mipLevel(i)
                        .baseArrayLayer(0)
                        .layerCount(img.layers);

                vkCmdBlitImage(cmd, img.image, VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL,
                        img.image, VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL, blit, VK_FILTER_LINEAR);

                transitionImageLayout(cmd, img.image, img.format, VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL,
                        VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL, 0, img.layers, i - 1, 1, VK_IMAGE_ASPECT_COLOR_BIT);

                mipWidth = nextWidth;
                mipHeight = nextHeight;
            }
        }
        transitionImageLayout(cmd, img.image, img.format, VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL,
                VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL, 0, img.layers, img.mipLevels - 1, 1,
                VK_IMAGE_ASPECT_COLOR_BIT);
        img.layout = VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL;
        endSingleTimeCommands(cmd);
    }

    private void uploadPixels(AllocatedImage img, int layer, int[] pixels, int width, int height) {
        int pixelCount = width * height;
        long byteSize = (long) pixelCount * Integer.BYTES;
        AllocatedBuffer staging = createBuffer(byteSize, VK_BUFFER_USAGE_TRANSFER_SRC_BIT,
                VK_MEMORY_PROPERTY_HOST_VISIBLE_BIT | VK_MEMORY_PROPERTY_HOST_COHERENT_BIT, true);
        try {
            ByteBuffer dst = MemoryUtil.memByteBuffer(staging.mappedAddress, (int) byteSize);
            dst.asIntBuffer().put(pixels, 0, pixelCount);

            VkCommandBuffer cmd = beginSingleTimeCommands();
            transitionImageLayout(cmd, img.image, img.format, img.layout,
                    VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL, 0, img.layers, 0, img.mipLevels, VK_IMAGE_ASPECT_COLOR_BIT);

            try (MemoryStack stack = stackPush()) {
                VkBufferImageCopy.Buffer region = VkBufferImageCopy.calloc(1, stack)
                        .bufferOffset(0)
                        .bufferRowLength(0)
                        .bufferImageHeight(0);
                region.imageSubresource()
                        .aspectMask(VK_IMAGE_ASPECT_COLOR_BIT)
                        .mipLevel(0)
                        .baseArrayLayer(layer)
                        .layerCount(1);
                region.imageOffset().set(0, 0, 0);
                region.imageExtent().set(width, height, 1);
                vkCmdCopyBufferToImage(cmd, staging.buffer, img.image, VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL, region);
            }

            transitionImageLayout(cmd, img.image, img.format, VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL,
                    VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL, 0, img.layers, 0, img.mipLevels,
                    VK_IMAGE_ASPECT_COLOR_BIT);
            img.layout = VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL;
            endSingleTimeCommands(cmd);
        } finally {
            destroyBuffer(staging);
        }
    }

    VkCommandBuffer beginSingleTimeCommands() {
        try (MemoryStack stack = stackPush()) {
            VkCommandBufferAllocateInfo alloc = VkCommandBufferAllocateInfo.calloc(stack)
                    .sType$Default()
                    .level(VK_COMMAND_BUFFER_LEVEL_PRIMARY)
                    .commandPool(commandPool)
                    .commandBufferCount(1);
            PointerBuffer pCmd = stack.mallocPointer(1);
            vkCheck(vkAllocateCommandBuffers(device, alloc, pCmd), "vkAllocateCommandBuffers");
            VkCommandBuffer cmd = new VkCommandBuffer(pCmd.get(0), device);

            VkCommandBufferBeginInfo begin = VkCommandBufferBeginInfo.calloc(stack)
                    .sType$Default()
                    .flags(VK_COMMAND_BUFFER_USAGE_ONE_TIME_SUBMIT_BIT);
            vkCheck(vkBeginCommandBuffer(cmd, begin), "vkBeginCommandBuffer");
            return cmd;
        }
    }

    void endSingleTimeCommands(VkCommandBuffer cmd) {
        try (MemoryStack stack = stackPush()) {
            vkCheck(vkEndCommandBuffer(cmd), "vkEndCommandBuffer");
            VkSubmitInfo submit = VkSubmitInfo.calloc(stack)
                    .sType$Default()
                    .pCommandBuffers(stack.pointers(cmd));
            vkCheck(vkQueueSubmit(graphicsQueue, submit, VK_NULL_HANDLE), "vkQueueSubmit");
            vkCheck(vkQueueWaitIdle(graphicsQueue), "vkQueueWaitIdle");
            vkFreeCommandBuffers(device, commandPool, cmd);
        }
    }

    static void transitionImageLayout(VkCommandBuffer cmd, long image, int format, int oldLayout, int newLayout,
            int baseLayer, int layerCount, int baseMip, int levelCount, int aspectMask) {
        if (oldLayout == newLayout)
            return;

        try (MemoryStack stack = stackPush()) {
            int srcAccess = 0;
            int srcStage = VK_PIPELINE_STAGE_TOP_OF_PIPE_BIT;
            switch (oldLayout) {
                case VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL -> {
                    srcAccess = VK_ACCESS_COLOR_ATTACHMENT_READ_BIT | VK_ACCESS_COLOR_ATTACHMENT_WRITE_BIT;
                    srcStage = VK_PIPELINE_STAGE_COLOR_ATTACHMENT_OUTPUT_BIT;
                }
                case VK_IMAGE_LAYOUT_DEPTH_STENCIL_ATTACHMENT_OPTIMAL -> {
                    srcAccess = VK_ACCESS_DEPTH_STENCIL_ATTACHMENT_READ_BIT
                            | VK_ACCESS_DEPTH_STENCIL_ATTACHMENT_WRITE_BIT;
                    srcStage = VK_PIPELINE_STAGE_EARLY_FRAGMENT_TESTS_BIT
                            | VK_PIPELINE_STAGE_LATE_FRAGMENT_TESTS_BIT;
                }
                case VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL -> {
                    srcAccess = VK_ACCESS_TRANSFER_READ_BIT;
                    srcStage = VK_PIPELINE_STAGE_TRANSFER_BIT;
                }
                case VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL -> {
                    srcAccess = VK_ACCESS_TRANSFER_WRITE_BIT;
                    srcStage = VK_PIPELINE_STAGE_TRANSFER_BIT;
                }
                case VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL -> {
                    srcAccess = VK_ACCESS_SHADER_READ_BIT;
                    srcStage = VK_PIPELINE_STAGE_FRAGMENT_SHADER_BIT;
                }
                case VK_IMAGE_LAYOUT_PRESENT_SRC_KHR -> {
                    srcAccess = 0;
                    srcStage = VK_PIPELINE_STAGE_COLOR_ATTACHMENT_OUTPUT_BIT | VK_PIPELINE_STAGE_TRANSFER_BIT;
                }
                default -> {}
            }

            int dstAccess = 0;
            int dstStage = VK_PIPELINE_STAGE_BOTTOM_OF_PIPE_BIT;
            switch (newLayout) {
                case VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL -> {
                    dstAccess = VK_ACCESS_COLOR_ATTACHMENT_READ_BIT | VK_ACCESS_COLOR_ATTACHMENT_WRITE_BIT;
                    dstStage = VK_PIPELINE_STAGE_COLOR_ATTACHMENT_OUTPUT_BIT;
                }
                case VK_IMAGE_LAYOUT_DEPTH_STENCIL_ATTACHMENT_OPTIMAL -> {
                    dstAccess = VK_ACCESS_DEPTH_STENCIL_ATTACHMENT_READ_BIT
                            | VK_ACCESS_DEPTH_STENCIL_ATTACHMENT_WRITE_BIT;
                    dstStage = VK_PIPELINE_STAGE_EARLY_FRAGMENT_TESTS_BIT
                            | VK_PIPELINE_STAGE_LATE_FRAGMENT_TESTS_BIT;
                }
                case VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL -> {
                    dstAccess = VK_ACCESS_TRANSFER_READ_BIT;
                    dstStage = VK_PIPELINE_STAGE_TRANSFER_BIT;
                }
                case VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL -> {
                    dstAccess = VK_ACCESS_TRANSFER_WRITE_BIT;
                    dstStage = VK_PIPELINE_STAGE_TRANSFER_BIT;
                }
                case VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL -> {
                    dstAccess = VK_ACCESS_SHADER_READ_BIT;
                    dstStage = VK_PIPELINE_STAGE_FRAGMENT_SHADER_BIT;
                }
                case VK_IMAGE_LAYOUT_PRESENT_SRC_KHR -> {
                    dstAccess = 0;
                    dstStage = VK_PIPELINE_STAGE_BOTTOM_OF_PIPE_BIT;
                }
                default -> mmWarning("Unhandled Vulkan layout transition {} -> {}", oldLayout, newLayout);
            }

            VkImageMemoryBarrier.Buffer barrier = VkImageMemoryBarrier.calloc(1, stack)
                    .sType$Default()
                    .oldLayout(oldLayout)
                    .newLayout(newLayout)
                    .srcQueueFamilyIndex(VK_QUEUE_FAMILY_IGNORED)
                    .dstQueueFamilyIndex(VK_QUEUE_FAMILY_IGNORED)
                    .image(image)
                    .srcAccessMask(srcAccess)
                    .dstAccessMask(dstAccess);
            barrier.subresourceRange()
                    .aspectMask(aspectMask)
                    .baseMipLevel(baseMip)
                    .levelCount(levelCount)
                    .baseArrayLayer(baseLayer)
                    .layerCount(layerCount);

            vkCmdPipelineBarrier(cmd, srcStage, dstStage, 0, null, null, barrier);
        }
    }

    static final int VK_IMAGE_LAYOUT_PRESENT_SRC_KHR = org.lwjgl.vulkan.KHRSwapchain.VK_IMAGE_LAYOUT_PRESENT_SRC_KHR;

    int findDepthFormat() {
        try (MemoryStack stack = stackPush()) {
            org.lwjgl.vulkan.VkFormatProperties props = org.lwjgl.vulkan.VkFormatProperties.calloc(stack);
            for (int format : new int[] {VK_FORMAT_D32_SFLOAT, VK_FORMAT_D32_SFLOAT_S8_UINT, VK_FORMAT_D24_UNORM_S8_UINT}) {
                vkGetPhysicalDeviceFormatProperties(physicalDevice, format, props);
                int required = VK_FORMAT_FEATURE_DEPTH_STENCIL_ATTACHMENT_BIT | VK_FORMAT_FEATURE_SAMPLED_IMAGE_BIT;
                if ((props.optimalTilingFeatures() & required) == required)
                    return format;
            }
            return VK_FORMAT_D32_SFLOAT;
        }
    }

    static void copyToMapped(ByteBuffer dst, long offset, int src) {
        dst.putInt((int) offset, src);
    }

    static void copyBytes(long srcAddr, long dstAddr, long size) {
        memCopy(srcAddr, dstAddr, size);
    }

    static String ptrToString(long address) {
        return memUTF8(address);
    }
}

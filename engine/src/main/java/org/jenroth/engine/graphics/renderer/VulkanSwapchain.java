package org.jenroth.engine.graphics.renderer;

import static org.lwjgl.system.MemoryStack.stackPush;
import static org.lwjgl.vulkan.KHRSurface.*;
import static org.lwjgl.vulkan.KHRSwapchain.*;
import static org.lwjgl.vulkan.VK10.*;
import static org.jenroth.engine.graphics.renderer.VulkanCheck.vkCheck;

import java.nio.IntBuffer;
import java.nio.LongBuffer;

import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.vulkan.VkAttachmentDescription;
import org.lwjgl.vulkan.VkAttachmentReference;
import org.lwjgl.vulkan.VkCommandBuffer;
import org.lwjgl.vulkan.VkCommandBufferAllocateInfo;
import org.lwjgl.vulkan.VkFenceCreateInfo;
import org.lwjgl.vulkan.VkFramebufferCreateInfo;
import org.lwjgl.vulkan.VkImageViewCreateInfo;
import org.lwjgl.vulkan.VkRenderPassCreateInfo;
import org.lwjgl.vulkan.VkSemaphoreCreateInfo;
import org.lwjgl.vulkan.VkSubpassDependency;
import org.lwjgl.vulkan.VkSubpassDescription;
import org.lwjgl.vulkan.VkSurfaceCapabilitiesKHR;
import org.lwjgl.vulkan.VkSurfaceFormatKHR;
import org.lwjgl.vulkan.VkSwapchainCreateInfoKHR;

/**
 * Manages the Vulkan swapchain, swapchain image views, overlay render pass/framebuffers, and per-frame sync objects.
 */
final class VulkanSwapchain implements AutoCloseable {
    static final int MAX_FRAMES_IN_FLIGHT = 2;

    private final VulkanContext ctx;
    private long swapchain = VK_NULL_HANDLE;
    private int format = VK_FORMAT_B8G8R8A8_UNORM;
    private int width = 0;
    private int height = 0;
    private long[] images = new long[0];
    private long[] imageViews = new long[0];
    private int[] imageLayouts = new int[0];
    private long overlayRenderPass = VK_NULL_HANDLE;
    private long[] framebuffers = new long[0];
    private long[] renderFinishedSemaphores = new long[0];

    private final long[] imageAvailableSemaphores = new long[MAX_FRAMES_IN_FLIGHT];
    private final long[] inFlightFences = new long[MAX_FRAMES_IN_FLIGHT];
    private final VkCommandBuffer[] commandBuffers = new VkCommandBuffer[MAX_FRAMES_IN_FLIGHT];

    private boolean vsync;

    VulkanSwapchain(VulkanContext ctx, int width, int height, boolean vsync) {
        this.ctx = ctx;
        this.vsync = vsync;
        createSyncObjects();
        recreate(width, height, vsync);
    }

    @Override
    public void close() {
        destroySwapchainResources();
        if (overlayRenderPass != VK_NULL_HANDLE) {
            vkDestroyRenderPass(ctx.device(), overlayRenderPass, null);
            overlayRenderPass = VK_NULL_HANDLE;
        }
        for (int i = 0; i < MAX_FRAMES_IN_FLIGHT; i++) {
            if (imageAvailableSemaphores[i] != VK_NULL_HANDLE)
                vkDestroySemaphore(ctx.device(), imageAvailableSemaphores[i], null);
            if (inFlightFences[i] != VK_NULL_HANDLE)
                vkDestroyFence(ctx.device(), inFlightFences[i], null);
        }
    }

    void recreate(int requestedWidth, int requestedHeight, boolean vsync) {
        vkDeviceWaitIdle(ctx.device());
        this.vsync = vsync;
        destroySwapchainResources();

        try (MemoryStack stack = stackPush()) {
            VkSurfaceCapabilitiesKHR caps = VkSurfaceCapabilitiesKHR.calloc(stack);
            vkCheck(vkGetPhysicalDeviceSurfaceCapabilitiesKHR(ctx.physicalDevice(), ctx.surface(), caps),
                    "vkGetPhysicalDeviceSurfaceCapabilitiesKHR");

            VkSurfaceFormatKHR surfaceFormat = chooseSurfaceFormat(stack);
            format = surfaceFormat.format();
            int colorSpace = surfaceFormat.colorSpace();

            if (caps.currentExtent().width() != 0xFFFFFFFF) {
                width = caps.currentExtent().width();
                height = caps.currentExtent().height();
            } else {
                width = Math.clamp(requestedWidth, caps.minImageExtent().width(), caps.maxImageExtent().width());
                height = Math.clamp(requestedHeight, caps.minImageExtent().height(), caps.maxImageExtent().height());
            }
            width = Math.max(1, width);
            height = Math.max(1, height);

            int minImages = caps.minImageCount() + 1;
            if (caps.maxImageCount() > 0 && minImages > caps.maxImageCount())
                minImages = caps.maxImageCount();

            int presentMode = choosePresentMode(stack, this.vsync);

            int imageUsage = VK_IMAGE_USAGE_COLOR_ATTACHMENT_BIT | VK_IMAGE_USAGE_TRANSFER_DST_BIT;
            if ((caps.supportedUsageFlags() & VK_IMAGE_USAGE_TRANSFER_DST_BIT) == 0)
                imageUsage = VK_IMAGE_USAGE_COLOR_ATTACHMENT_BIT;

            VkSwapchainCreateInfoKHR createInfo = VkSwapchainCreateInfoKHR.calloc(stack)
                    .sType$Default()
                    .surface(ctx.surface())
                    .minImageCount(minImages)
                    .imageFormat(format)
                    .imageColorSpace(colorSpace)
                    .imageArrayLayers(1)
                    .imageUsage(imageUsage)
                    .preTransform(caps.currentTransform())
                    .compositeAlpha(chooseCompositeAlpha(caps.supportedCompositeAlpha()))
                    .presentMode(presentMode)
                    .clipped(true)
                    .oldSwapchain(VK_NULL_HANDLE);
            createInfo.imageExtent().set(width, height);

            if (ctx.graphicsQueueFamily() != ctx.presentQueueFamily()) {
                createInfo.imageSharingMode(VK_SHARING_MODE_CONCURRENT)
                        .pQueueFamilyIndices(stack.ints(ctx.graphicsQueueFamily(), ctx.presentQueueFamily()));
            } else {
                createInfo.imageSharingMode(VK_SHARING_MODE_EXCLUSIVE);
            }

            LongBuffer pSwapchain = stack.mallocLong(1);
            vkCheck(vkCreateSwapchainKHR(ctx.device(), createInfo, null, pSwapchain), "vkCreateSwapchainKHR");
            swapchain = pSwapchain.get(0);

            IntBuffer imageCount = stack.mallocInt(1);
            vkCheck(vkGetSwapchainImagesKHR(ctx.device(), swapchain, imageCount, null), "vkGetSwapchainImagesKHR");
            LongBuffer pImages = stack.mallocLong(imageCount.get(0));
            vkCheck(vkGetSwapchainImagesKHR(ctx.device(), swapchain, imageCount, pImages), "vkGetSwapchainImagesKHR");

            images = new long[imageCount.get(0)];
            imageViews = new long[images.length];
            imageLayouts = new int[images.length];
            renderFinishedSemaphores = new long[images.length];
            VkSemaphoreCreateInfo semInfo = VkSemaphoreCreateInfo.calloc(stack).sType$Default();
            LongBuffer pSem = stack.mallocLong(1);
            for (int i = 0; i < images.length; i++) {
                images[i] = pImages.get(i);
                imageLayouts[i] = VK_IMAGE_LAYOUT_UNDEFINED;
                vkCheck(vkCreateSemaphore(ctx.device(), semInfo, null, pSem), "vkCreateSemaphore");
                renderFinishedSemaphores[i] = pSem.get(0);

                VkImageViewCreateInfo viewInfo = VkImageViewCreateInfo.calloc(stack)
                        .sType$Default()
                        .image(images[i])
                        .viewType(VK_IMAGE_VIEW_TYPE_2D)
                        .format(format);
                viewInfo.subresourceRange()
                        .aspectMask(VK_IMAGE_ASPECT_COLOR_BIT)
                        .baseMipLevel(0)
                        .levelCount(1)
                        .baseArrayLayer(0)
                        .layerCount(1);
                LongBuffer pView = stack.mallocLong(1);
                vkCheck(vkCreateImageView(ctx.device(), viewInfo, null, pView), "vkCreateImageView");
                imageViews[i] = pView.get(0);
            }

            if (overlayRenderPass == VK_NULL_HANDLE)
                overlayRenderPass = createOverlayRenderPass();
            createFramebuffers();
        }
    }

    long handle() {
        return swapchain;
    }

    int format() {
        return format;
    }

    int width() {
        return width;
    }

    int height() {
        return height;
    }

    boolean vsync() {
        return vsync;
    }

    long image(int index) {
        return images[index];
    }

    int imageLayout(int index) {
        return imageLayouts[index];
    }

    void setImageLayout(int index, int layout) {
        imageLayouts[index] = layout;
    }

    long overlayRenderPass() {
        return overlayRenderPass;
    }

    long framebuffer(int index) {
        return framebuffers[index];
    }

    long imageAvailableSemaphore(int frameIndex) {
        return imageAvailableSemaphores[frameIndex];
    }

    long renderFinishedSemaphore(int imageIndex) {
        return renderFinishedSemaphores[imageIndex];
    }

    long inFlightFence(int frameIndex) {
        return inFlightFences[frameIndex];
    }

    VkCommandBuffer commandBuffer(int frameIndex) {
        return commandBuffers[frameIndex];
    }

    private void destroySwapchainResources() {
        for (long sem : renderFinishedSemaphores)
            if (sem != VK_NULL_HANDLE)
                vkDestroySemaphore(ctx.device(), sem, null);
        renderFinishedSemaphores = new long[0];

        for (long fb : framebuffers)
            if (fb != VK_NULL_HANDLE)
                vkDestroyFramebuffer(ctx.device(), fb, null);
        framebuffers = new long[0];

        for (long view : imageViews)
            if (view != VK_NULL_HANDLE)
                vkDestroyImageView(ctx.device(), view, null);
        imageViews = new long[0];
        images = new long[0];
        imageLayouts = new int[0];

        if (swapchain != VK_NULL_HANDLE) {
            vkDestroySwapchainKHR(ctx.device(), swapchain, null);
            swapchain = VK_NULL_HANDLE;
        }
    }

    private void createSyncObjects() {
        try (MemoryStack stack = stackPush()) {
            VkSemaphoreCreateInfo semInfo = VkSemaphoreCreateInfo.calloc(stack).sType$Default();
            VkFenceCreateInfo fenceInfo = VkFenceCreateInfo.calloc(stack)
                    .sType$Default()
                    .flags(VK_FENCE_CREATE_SIGNALED_BIT);
            LongBuffer pHandle = stack.mallocLong(1);

            VkCommandBufferAllocateInfo cmdAlloc = VkCommandBufferAllocateInfo.calloc(stack)
                    .sType$Default()
                    .level(VK_COMMAND_BUFFER_LEVEL_PRIMARY)
                    .commandPool(ctx.commandPool())
                    .commandBufferCount(MAX_FRAMES_IN_FLIGHT);
            PointerBuffer pCmds = stack.mallocPointer(MAX_FRAMES_IN_FLIGHT);
            vkCheck(vkAllocateCommandBuffers(ctx.device(), cmdAlloc, pCmds), "vkAllocateCommandBuffers");

            for (int i = 0; i < MAX_FRAMES_IN_FLIGHT; i++) {
                vkCheck(vkCreateSemaphore(ctx.device(), semInfo, null, pHandle), "vkCreateSemaphore");
                imageAvailableSemaphores[i] = pHandle.get(0);
                vkCheck(vkCreateFence(ctx.device(), fenceInfo, null, pHandle), "vkCreateFence");
                inFlightFences[i] = pHandle.get(0);
                commandBuffers[i] = new VkCommandBuffer(pCmds.get(i), ctx.device());
            }
        }
    }

    private long createOverlayRenderPass() {
        try (MemoryStack stack = stackPush()) {
            VkAttachmentDescription.Buffer color = VkAttachmentDescription.calloc(1, stack)
                    .format(format)
                    .samples(VK_SAMPLE_COUNT_1_BIT)
                    .loadOp(VK_ATTACHMENT_LOAD_OP_LOAD)
                    .storeOp(VK_ATTACHMENT_STORE_OP_STORE)
                    .stencilLoadOp(VK_ATTACHMENT_LOAD_OP_DONT_CARE)
                    .stencilStoreOp(VK_ATTACHMENT_STORE_OP_DONT_CARE)
                    .initialLayout(VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL)
                    .finalLayout(VK_IMAGE_LAYOUT_PRESENT_SRC_KHR);

            VkAttachmentReference.Buffer colorRef = VkAttachmentReference.calloc(1, stack)
                    .attachment(0)
                    .layout(VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL);

            VkSubpassDescription.Buffer subpass = VkSubpassDescription.calloc(1, stack)
                    .pipelineBindPoint(VK_PIPELINE_BIND_POINT_GRAPHICS)
                    .colorAttachmentCount(1)
                    .pColorAttachments(colorRef);

            VkSubpassDependency.Buffer dep = VkSubpassDependency.calloc(1, stack)
                    .srcSubpass(VK_SUBPASS_EXTERNAL)
                    .dstSubpass(0)
                    .srcStageMask(VK_PIPELINE_STAGE_COLOR_ATTACHMENT_OUTPUT_BIT | VK_PIPELINE_STAGE_TRANSFER_BIT)
                    .srcAccessMask(VK_ACCESS_TRANSFER_WRITE_BIT | VK_ACCESS_COLOR_ATTACHMENT_WRITE_BIT)
                    .dstStageMask(VK_PIPELINE_STAGE_COLOR_ATTACHMENT_OUTPUT_BIT)
                    .dstAccessMask(VK_ACCESS_COLOR_ATTACHMENT_READ_BIT | VK_ACCESS_COLOR_ATTACHMENT_WRITE_BIT);

            VkRenderPassCreateInfo info = VkRenderPassCreateInfo.calloc(stack)
                    .sType$Default()
                    .pAttachments(color)
                    .pSubpasses(subpass)
                    .pDependencies(dep);

            LongBuffer pPass = stack.mallocLong(1);
            vkCheck(vkCreateRenderPass(ctx.device(), info, null, pPass), "vkCreateRenderPass(overlay)");
            return pPass.get(0);
        }
    }

    private void createFramebuffers() {
        try (MemoryStack stack = stackPush()) {
            framebuffers = new long[imageViews.length];
            LongBuffer pFb = stack.mallocLong(1);
            for (int i = 0; i < imageViews.length; i++) {
                VkFramebufferCreateInfo fbInfo = VkFramebufferCreateInfo.calloc(stack)
                        .sType$Default()
                        .renderPass(overlayRenderPass)
                        .pAttachments(stack.longs(imageViews[i]))
                        .width(width)
                        .height(height)
                        .layers(1);
                vkCheck(vkCreateFramebuffer(ctx.device(), fbInfo, null, pFb), "vkCreateFramebuffer(swapchain)");
                framebuffers[i] = pFb.get(0);
            }
        }
    }

    private VkSurfaceFormatKHR chooseSurfaceFormat(MemoryStack stack) {
        IntBuffer count = stack.mallocInt(1);
        vkCheck(vkGetPhysicalDeviceSurfaceFormatsKHR(ctx.physicalDevice(), ctx.surface(), count, null),
                "vkGetPhysicalDeviceSurfaceFormatsKHR");
        VkSurfaceFormatKHR.Buffer formats = VkSurfaceFormatKHR.calloc(count.get(0), stack);
        vkCheck(vkGetPhysicalDeviceSurfaceFormatsKHR(ctx.physicalDevice(), ctx.surface(), count, formats),
                "vkGetPhysicalDeviceSurfaceFormatsKHR");

        for (int i = 0; i < count.get(0); i++) {
            int f = formats.get(i).format();
            if ((f == VK_FORMAT_B8G8R8A8_UNORM || f == VK_FORMAT_R8G8B8A8_UNORM)
                    && formats.get(i).colorSpace() == VK_COLOR_SPACE_SRGB_NONLINEAR_KHR) {
                return formats.get(i);
            }
        }
        return formats.get(0);
    }

    private static int chooseCompositeAlpha(int supported) {
        if ((supported & VK_COMPOSITE_ALPHA_OPAQUE_BIT_KHR) != 0)
            return VK_COMPOSITE_ALPHA_OPAQUE_BIT_KHR;
        if ((supported & VK_COMPOSITE_ALPHA_PRE_MULTIPLIED_BIT_KHR) != 0)
            return VK_COMPOSITE_ALPHA_PRE_MULTIPLIED_BIT_KHR;
        if ((supported & VK_COMPOSITE_ALPHA_POST_MULTIPLIED_BIT_KHR) != 0)
            return VK_COMPOSITE_ALPHA_POST_MULTIPLIED_BIT_KHR;
        return VK_COMPOSITE_ALPHA_INHERIT_BIT_KHR;
    }

    private int choosePresentMode(MemoryStack stack, boolean vsync) {
        if (vsync)
            return VK_PRESENT_MODE_FIFO_KHR;

        IntBuffer count = stack.mallocInt(1);
        vkCheck(vkGetPhysicalDeviceSurfacePresentModesKHR(ctx.physicalDevice(), ctx.surface(), count, null),
                "vkGetPhysicalDeviceSurfacePresentModesKHR");
        IntBuffer modes = stack.mallocInt(count.get(0));
        vkCheck(vkGetPhysicalDeviceSurfacePresentModesKHR(ctx.physicalDevice(), ctx.surface(), count, modes),
                "vkGetPhysicalDeviceSurfacePresentModesKHR");

        boolean immediate = false;
        for (int i = 0; i < count.get(0); i++) {
            int mode = modes.get(i);
            if (mode == VK_PRESENT_MODE_MAILBOX_KHR)
                return VK_PRESENT_MODE_MAILBOX_KHR;
            if (mode == VK_PRESENT_MODE_IMMEDIATE_KHR)
                immediate = true;
        }
        return immediate ? VK_PRESENT_MODE_IMMEDIATE_KHR : VK_PRESENT_MODE_FIFO_KHR;
    }
}

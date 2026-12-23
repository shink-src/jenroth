package org.jenroth.engine.graphics.renderer;

import static org.lwjgl.system.MemoryStack.stackPush;
import static org.lwjgl.vulkan.VK10.*;
import static org.jenroth.engine.graphics.renderer.VulkanCheck.vkCheck;

import java.nio.LongBuffer;

import org.lwjgl.system.MemoryStack;
import org.lwjgl.vulkan.VkAttachmentDescription;
import org.lwjgl.vulkan.VkAttachmentReference;
import org.lwjgl.vulkan.VkCommandBuffer;
import org.lwjgl.vulkan.VkFramebufferCreateInfo;
import org.lwjgl.vulkan.VkRenderPassCreateInfo;
import org.lwjgl.vulkan.VkSubpassDependency;
import org.lwjgl.vulkan.VkSubpassDescription;

/**
 * Full 4:3 offscreen render target (color + depth), FSR 3 Native AA history targets,
 * and optional SVGF spatiotemporal wavelet denoiser G-buffer/history targets for path tracing.
 */
final class VulkanOffscreenTarget implements AutoCloseable {
    private final VulkanContext ctx;
    private final boolean hasSvgf;
    private int width = 0;
    private int height = 0;
    private final int depthFormat;

    private long mainRenderPass = VK_NULL_HANDLE;
    private long postRenderPass = VK_NULL_HANDLE;
    private long ptGeomRenderPass = VK_NULL_HANDLE;
    private long svgfTemporalRenderPass = VK_NULL_HANDLE;
    private long svgfAtrousRenderPass = VK_NULL_HANDLE;

    private VulkanContext.AllocatedImage color;
    private VulkanContext.AllocatedImage depth;
    private long depthSampleView = VK_NULL_HANDLE;
    private long mainFramebuffer = VK_NULL_HANDLE;
    private long colorPostFramebuffer = VK_NULL_HANDLE;

    private final VulkanContext.AllocatedImage[] history = new VulkanContext.AllocatedImage[2];
    private final long[] historyFramebuffers = new long[2];
    private int historyWriteIndex = 0;
    private boolean historyValid = false;

    // SVGF path-tracing demodulated G-buffer & HDR wavelet ping-pong targets (RT-capable GPUs only).
    private VulkanContext.AllocatedImage ptIrradiance;
    private VulkanContext.AllocatedImage ptAlbedo;
    private final VulkanContext.AllocatedImage[] ptNormal = new VulkanContext.AllocatedImage[2];
    private final VulkanContext.AllocatedImage[] ptHistIrradiance = new VulkanContext.AllocatedImage[2];
    private final VulkanContext.AllocatedImage[] ptHistMoments = new VulkanContext.AllocatedImage[2];
    private VulkanContext.AllocatedImage ptDenoiseA;
    private VulkanContext.AllocatedImage ptDenoiseB;

    private final long[] ptGeomFramebuffers = new long[2];
    private final long[] svgfTemporalFramebuffers = new long[2];
    private long svgfAtrousFramebufferA = VK_NULL_HANDLE;
    private long svgfAtrousFramebufferB = VK_NULL_HANDLE;
    private int ptHistoryWriteIndex = 0;
    private boolean ptHistoryValid = false;

    VulkanOffscreenTarget(VulkanContext ctx, int width, int height) {
        this.ctx = ctx;
        hasSvgf = ctx.supportsRayTracing();
        depthFormat = ctx.findDepthFormat();
        mainRenderPass = createMainRenderPass();
        postRenderPass = createPostRenderPass();
        if (hasSvgf) {
            ptGeomRenderPass = createPtGeomRenderPass();
            svgfTemporalRenderPass = createSvgfTemporalRenderPass();
            svgfAtrousRenderPass = createSvgfAtrousRenderPass();
        }
        recreate(width, height);
    }

    @Override
    public void close() {
        destroyTargets();
        if (mainRenderPass != VK_NULL_HANDLE) {
            vkDestroyRenderPass(ctx.device(), mainRenderPass, null);
            mainRenderPass = VK_NULL_HANDLE;
        }
        if (postRenderPass != VK_NULL_HANDLE) {
            vkDestroyRenderPass(ctx.device(), postRenderPass, null);
            postRenderPass = VK_NULL_HANDLE;
        }
        if (ptGeomRenderPass != VK_NULL_HANDLE) {
            vkDestroyRenderPass(ctx.device(), ptGeomRenderPass, null);
            ptGeomRenderPass = VK_NULL_HANDLE;
        }
        if (svgfTemporalRenderPass != VK_NULL_HANDLE) {
            vkDestroyRenderPass(ctx.device(), svgfTemporalRenderPass, null);
            svgfTemporalRenderPass = VK_NULL_HANDLE;
        }
        if (svgfAtrousRenderPass != VK_NULL_HANDLE) {
            vkDestroyRenderPass(ctx.device(), svgfAtrousRenderPass, null);
            svgfAtrousRenderPass = VK_NULL_HANDLE;
        }
    }

    void recreate(int width, int height) {
        width = Math.max(1, width);
        height = Math.max(1, height);
        destroyTargets();
        this.width = width;
        this.height = height;

        int colorUsage = VK_IMAGE_USAGE_COLOR_ATTACHMENT_BIT | VK_IMAGE_USAGE_SAMPLED_BIT
                | VK_IMAGE_USAGE_TRANSFER_SRC_BIT | VK_IMAGE_USAGE_TRANSFER_DST_BIT;
        color = ctx.createImage(width, height, 1, 1, VK_FORMAT_R8G8B8A8_UNORM, colorUsage,
                VK_IMAGE_ASPECT_COLOR_BIT, VK_IMAGE_VIEW_TYPE_2D);

        int depthUsage = VK_IMAGE_USAGE_DEPTH_STENCIL_ATTACHMENT_BIT | VK_IMAGE_USAGE_SAMPLED_BIT;
        int depthAspect = (depthFormat == VK_FORMAT_D24_UNORM_S8_UINT || depthFormat == VK_FORMAT_D32_SFLOAT_S8_UINT)
                ? (VK_IMAGE_ASPECT_DEPTH_BIT | VK_IMAGE_ASPECT_STENCIL_BIT)
                : VK_IMAGE_ASPECT_DEPTH_BIT;
        depth = ctx.createImage(width, height, 1, 1, depthFormat, depthUsage,
                depthAspect, VK_IMAGE_VIEW_TYPE_2D);
        // For sampling depth in shaders, we need a depth-only view when format has stencil.
        if (depthAspect != VK_IMAGE_ASPECT_DEPTH_BIT) {
            depthSampleView = createDepthOnlyView(depth.image, depthFormat);
        } else {
            depthSampleView = depth.view;
        }

        for (int i = 0; i < 2; i++) {
            history[i] = ctx.createImage(width, height, 1, 1, VK_FORMAT_R8G8B8A8_UNORM, colorUsage,
                    VK_IMAGE_ASPECT_COLOR_BIT, VK_IMAGE_VIEW_TYPE_2D);
        }

        int svgfUsage = VK_IMAGE_USAGE_COLOR_ATTACHMENT_BIT | VK_IMAGE_USAGE_SAMPLED_BIT
                | VK_IMAGE_USAGE_TRANSFER_DST_BIT;
        if (hasSvgf) {
            ptIrradiance = ctx.createImage(width, height, 1, 1, VK_FORMAT_R16G16B16A16_SFLOAT, svgfUsage,
                    VK_IMAGE_ASPECT_COLOR_BIT, VK_IMAGE_VIEW_TYPE_2D);
            ptAlbedo = ctx.createImage(width, height, 1, 1, VK_FORMAT_R8G8B8A8_UNORM, svgfUsage,
                    VK_IMAGE_ASPECT_COLOR_BIT, VK_IMAGE_VIEW_TYPE_2D);
            for (int i = 0; i < 2; i++) {
                ptNormal[i] = ctx.createImage(width, height, 1, 1, VK_FORMAT_R16G16B16A16_SFLOAT, svgfUsage,
                        VK_IMAGE_ASPECT_COLOR_BIT, VK_IMAGE_VIEW_TYPE_2D);
                ptHistIrradiance[i] = ctx.createImage(width, height, 1, 1, VK_FORMAT_R16G16B16A16_SFLOAT, svgfUsage,
                        VK_IMAGE_ASPECT_COLOR_BIT, VK_IMAGE_VIEW_TYPE_2D);
                ptHistMoments[i] = ctx.createImage(width, height, 1, 1, VK_FORMAT_R16G16B16A16_SFLOAT, svgfUsage,
                        VK_IMAGE_ASPECT_COLOR_BIT, VK_IMAGE_VIEW_TYPE_2D);
            }
            ptDenoiseA = ctx.createImage(width, height, 1, 1, VK_FORMAT_R16G16B16A16_SFLOAT, svgfUsage,
                    VK_IMAGE_ASPECT_COLOR_BIT, VK_IMAGE_VIEW_TYPE_2D);
            ptDenoiseB = ctx.createImage(width, height, 1, 1, VK_FORMAT_R16G16B16A16_SFLOAT, svgfUsage,
                    VK_IMAGE_ASPECT_COLOR_BIT, VK_IMAGE_VIEW_TYPE_2D);
        }

        VkCommandBuffer cmd = ctx.beginSingleTimeCommands();
        VulkanContext.transitionImageLayout(cmd, color.image, color.format, VK_IMAGE_LAYOUT_UNDEFINED,
                VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL, 0, 1, 0, 1, VK_IMAGE_ASPECT_COLOR_BIT);
        color.layout = VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL;

        VulkanContext.transitionImageLayout(cmd, depth.image, depth.format, VK_IMAGE_LAYOUT_UNDEFINED,
                VK_IMAGE_LAYOUT_DEPTH_STENCIL_ATTACHMENT_OPTIMAL, 0, 1, 0, 1, depthAspect);
        depth.layout = VK_IMAGE_LAYOUT_DEPTH_STENCIL_ATTACHMENT_OPTIMAL;

        for (int i = 0; i < 2; i++) {
            transitionToShaderRead(cmd, history[i]);
        }
        if (hasSvgf) {
            transitionToShaderRead(cmd, ptIrradiance);
            transitionToShaderRead(cmd, ptAlbedo);
            for (int i = 0; i < 2; i++) {
                transitionToShaderRead(cmd, ptNormal[i]);
                transitionToShaderRead(cmd, ptHistIrradiance[i]);
                transitionToShaderRead(cmd, ptHistMoments[i]);
            }
            transitionToShaderRead(cmd, ptDenoiseA);
            transitionToShaderRead(cmd, ptDenoiseB);
        }
        ctx.endSingleTimeCommands(cmd);

        try (MemoryStack stack = stackPush()) {
            LongBuffer pFb = stack.mallocLong(1);
            VkFramebufferCreateInfo mainFbInfo = VkFramebufferCreateInfo.calloc(stack)
                    .sType$Default()
                    .renderPass(mainRenderPass)
                    .pAttachments(stack.longs(color.view, depth.view))
                    .width(width)
                    .height(height)
                    .layers(1);
            vkCheck(vkCreateFramebuffer(ctx.device(), mainFbInfo, null, pFb), "vkCreateFramebuffer(offscreen)");
            mainFramebuffer = pFb.get(0);

            VkFramebufferCreateInfo colorFbInfo = VkFramebufferCreateInfo.calloc(stack)
                    .sType$Default()
                    .renderPass(postRenderPass)
                    .pAttachments(stack.longs(color.view))
                    .width(width)
                    .height(height)
                    .layers(1);
            vkCheck(vkCreateFramebuffer(ctx.device(), colorFbInfo, null, pFb), "vkCreateFramebuffer(rcas)");
            colorPostFramebuffer = pFb.get(0);

            for (int i = 0; i < 2; i++) {
                VkFramebufferCreateInfo histFbInfo = VkFramebufferCreateInfo.calloc(stack)
                        .sType$Default()
                        .renderPass(postRenderPass)
                        .pAttachments(stack.longs(history[i].view))
                        .width(width)
                        .height(height)
                        .layers(1);
                vkCheck(vkCreateFramebuffer(ctx.device(), histFbInfo, null, pFb), "vkCreateFramebuffer(history)");
                historyFramebuffers[i] = pFb.get(0);
            }

            if (hasSvgf) {
                for (int i = 0; i < 2; i++) {
                    VkFramebufferCreateInfo ptGeomFb = VkFramebufferCreateInfo.calloc(stack)
                            .sType$Default()
                            .renderPass(ptGeomRenderPass)
                            .pAttachments(stack.longs(ptIrradiance.view, ptAlbedo.view,
                                    ptNormal[i].view, depth.view))
                            .width(width)
                            .height(height)
                            .layers(1);
                    vkCheck(vkCreateFramebuffer(ctx.device(), ptGeomFb, null, pFb), "vkCreateFramebuffer(ptGeom)");
                    ptGeomFramebuffers[i] = pFb.get(0);

                    VkFramebufferCreateInfo tempFb = VkFramebufferCreateInfo.calloc(stack)
                            .sType$Default()
                            .renderPass(svgfTemporalRenderPass)
                            .pAttachments(stack.longs(ptHistIrradiance[i].view, ptHistMoments[i].view))
                            .width(width)
                            .height(height)
                            .layers(1);
                    vkCheck(vkCreateFramebuffer(ctx.device(), tempFb, null, pFb),
                            "vkCreateFramebuffer(svgfTemporal)");
                    svgfTemporalFramebuffers[i] = pFb.get(0);
                }

                VkFramebufferCreateInfo atrousA = VkFramebufferCreateInfo.calloc(stack)
                        .sType$Default()
                        .renderPass(svgfAtrousRenderPass)
                        .pAttachments(stack.longs(ptDenoiseA.view))
                        .width(width)
                        .height(height)
                        .layers(1);
                vkCheck(vkCreateFramebuffer(ctx.device(), atrousA, null, pFb), "vkCreateFramebuffer(svgfAtrousA)");
                svgfAtrousFramebufferA = pFb.get(0);

                VkFramebufferCreateInfo atrousB = VkFramebufferCreateInfo.calloc(stack)
                        .sType$Default()
                        .renderPass(svgfAtrousRenderPass)
                        .pAttachments(stack.longs(ptDenoiseB.view))
                        .width(width)
                        .height(height)
                        .layers(1);
                vkCheck(vkCreateFramebuffer(ctx.device(), atrousB, null, pFb), "vkCreateFramebuffer(svgfAtrousB)");
                svgfAtrousFramebufferB = pFb.get(0);
            }
        }

        historyValid = false;
        historyWriteIndex = 0;
        resetPtHistory();
        ptHistoryWriteIndex = 0;
    }

    private static void transitionToShaderRead(VkCommandBuffer cmd, VulkanContext.AllocatedImage img) {
        VulkanContext.transitionImageLayout(cmd, img.image, img.format, VK_IMAGE_LAYOUT_UNDEFINED,
                VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL, 0, 1, 0, 1, VK_IMAGE_ASPECT_COLOR_BIT);
        img.layout = VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL;
    }

    int width() {
        return width;
    }

    int height() {
        return height;
    }

    int depthFormat() {
        return depthFormat;
    }

    int depthAspectMask() {
        return (depthFormat == VK_FORMAT_D24_UNORM_S8_UINT || depthFormat == VK_FORMAT_D32_SFLOAT_S8_UINT)
                ? (VK_IMAGE_ASPECT_DEPTH_BIT | VK_IMAGE_ASPECT_STENCIL_BIT)
                : VK_IMAGE_ASPECT_DEPTH_BIT;
    }

    long mainRenderPass() {
        return mainRenderPass;
    }

    long postRenderPass() {
        return postRenderPass;
    }

    long ptGeomRenderPass() {
        return ptGeomRenderPass;
    }

    long svgfTemporalRenderPass() {
        return svgfTemporalRenderPass;
    }

    long svgfAtrousRenderPass() {
        return svgfAtrousRenderPass;
    }

    long mainFramebuffer() {
        return mainFramebuffer;
    }

    long colorPostFramebuffer() {
        return colorPostFramebuffer;
    }

    long ptGeomWriteFramebuffer() {
        return ptGeomFramebuffers[ptHistoryWriteIndex];
    }

    long svgfTemporalWriteFramebuffer() {
        return svgfTemporalFramebuffers[ptHistoryWriteIndex];
    }

    long svgfAtrousFramebufferA() {
        return svgfAtrousFramebufferA;
    }

    long svgfAtrousFramebufferB() {
        return svgfAtrousFramebufferB;
    }

    VulkanContext.AllocatedImage color() {
        return color;
    }

    VulkanContext.AllocatedImage depth() {
        return depth;
    }

    long depthSampleView() {
        return depthSampleView;
    }

    VulkanContext.AllocatedImage historyRead() {
        return history[1 - historyWriteIndex];
    }

    VulkanContext.AllocatedImage historyWrite() {
        return history[historyWriteIndex];
    }

    long historyWriteFramebuffer() {
        return historyFramebuffers[historyWriteIndex];
    }

    boolean isHistoryValid() {
        return historyValid;
    }

    void markHistoryValidAndSwap() {
        historyValid = true;
        historyWriteIndex = 1 - historyWriteIndex;
    }

    void resetHistory() {
        historyValid = false;
    }

    VulkanContext.AllocatedImage ptIrradiance() {
        return ptIrradiance;
    }

    VulkanContext.AllocatedImage ptAlbedo() {
        return ptAlbedo;
    }

    VulkanContext.AllocatedImage ptNormalWrite() {
        return ptNormal[ptHistoryWriteIndex];
    }

    VulkanContext.AllocatedImage ptNormalRead() {
        return ptNormal[1 - ptHistoryWriteIndex];
    }

    VulkanContext.AllocatedImage ptHistIrradianceWrite() {
        return ptHistIrradiance[ptHistoryWriteIndex];
    }

    VulkanContext.AllocatedImage ptHistIrradianceRead() {
        return ptHistIrradiance[1 - ptHistoryWriteIndex];
    }

    VulkanContext.AllocatedImage ptHistMomentsWrite() {
        return ptHistMoments[ptHistoryWriteIndex];
    }

    VulkanContext.AllocatedImage ptHistMomentsRead() {
        return ptHistMoments[1 - ptHistoryWriteIndex];
    }

    VulkanContext.AllocatedImage ptDenoiseA() {
        return ptDenoiseA;
    }

    VulkanContext.AllocatedImage ptDenoiseB() {
        return ptDenoiseB;
    }

    boolean isPtHistoryValid() {
        return ptHistoryValid;
    }

    void markPtHistoryValidAndSwap() {
        ptHistoryValid = true;
        ptHistoryWriteIndex = 1 - ptHistoryWriteIndex;
    }

    void resetPtHistory() {
        ptHistoryValid = false;
    }

    private void destroyTargets() {
        if (mainFramebuffer != VK_NULL_HANDLE) {
            vkDestroyFramebuffer(ctx.device(), mainFramebuffer, null);
            mainFramebuffer = VK_NULL_HANDLE;
        }
        if (colorPostFramebuffer != VK_NULL_HANDLE) {
            vkDestroyFramebuffer(ctx.device(), colorPostFramebuffer, null);
            colorPostFramebuffer = VK_NULL_HANDLE;
        }
        if (svgfAtrousFramebufferA != VK_NULL_HANDLE) {
            vkDestroyFramebuffer(ctx.device(), svgfAtrousFramebufferA, null);
            svgfAtrousFramebufferA = VK_NULL_HANDLE;
        }
        if (svgfAtrousFramebufferB != VK_NULL_HANDLE) {
            vkDestroyFramebuffer(ctx.device(), svgfAtrousFramebufferB, null);
            svgfAtrousFramebufferB = VK_NULL_HANDLE;
        }
        for (int i = 0; i < 2; i++) {
            if (historyFramebuffers[i] != VK_NULL_HANDLE) {
                vkDestroyFramebuffer(ctx.device(), historyFramebuffers[i], null);
                historyFramebuffers[i] = VK_NULL_HANDLE;
            }
            if (ptGeomFramebuffers[i] != VK_NULL_HANDLE) {
                vkDestroyFramebuffer(ctx.device(), ptGeomFramebuffers[i], null);
                ptGeomFramebuffers[i] = VK_NULL_HANDLE;
            }
            if (svgfTemporalFramebuffers[i] != VK_NULL_HANDLE) {
                vkDestroyFramebuffer(ctx.device(), svgfTemporalFramebuffers[i], null);
                svgfTemporalFramebuffers[i] = VK_NULL_HANDLE;
            }
            ctx.destroyImage(history[i]);
            history[i] = null;
            ctx.destroyImage(ptNormal[i]);
            ptNormal[i] = null;
            ctx.destroyImage(ptHistIrradiance[i]);
            ptHistIrradiance[i] = null;
            ctx.destroyImage(ptHistMoments[i]);
            ptHistMoments[i] = null;
        }
        ctx.destroyImage(ptIrradiance);
        ptIrradiance = null;
        ctx.destroyImage(ptAlbedo);
        ptAlbedo = null;
        ctx.destroyImage(ptDenoiseA);
        ptDenoiseA = null;
        ctx.destroyImage(ptDenoiseB);
        ptDenoiseB = null;

        if (depthSampleView != VK_NULL_HANDLE && depth != null && depthSampleView != depth.view) {
            vkDestroyImageView(ctx.device(), depthSampleView, null);
        }
        depthSampleView = VK_NULL_HANDLE;
        ctx.destroyImage(depth);
        depth = null;
        ctx.destroyImage(color);
        color = null;
    }

    private long createDepthOnlyView(long image, int format) {
        try (MemoryStack stack = stackPush()) {
            org.lwjgl.vulkan.VkImageViewCreateInfo viewInfo = org.lwjgl.vulkan.VkImageViewCreateInfo.calloc(stack)
                    .sType$Default()
                    .image(image)
                    .viewType(VK_IMAGE_VIEW_TYPE_2D)
                    .format(format);
            viewInfo.subresourceRange()
                    .aspectMask(VK_IMAGE_ASPECT_DEPTH_BIT)
                    .baseMipLevel(0)
                    .levelCount(1)
                    .baseArrayLayer(0)
                    .layerCount(1);
            LongBuffer pView = stack.mallocLong(1);
            vkCheck(vkCreateImageView(ctx.device(), viewInfo, null, pView), "vkCreateImageView(depthSample)");
            return pView.get(0);
        }
    }

    private long createMainRenderPass() {
        try (MemoryStack stack = stackPush()) {
            VkAttachmentDescription.Buffer attachments = VkAttachmentDescription.calloc(2, stack);
            initColorAttachment(attachments.get(0), VK_FORMAT_R8G8B8A8_UNORM);
            attachments.get(1)
                    .format(depthFormat)
                    .samples(VK_SAMPLE_COUNT_1_BIT)
                    .loadOp(VK_ATTACHMENT_LOAD_OP_LOAD)
                    .storeOp(VK_ATTACHMENT_STORE_OP_STORE)
                    .stencilLoadOp(VK_ATTACHMENT_LOAD_OP_DONT_CARE)
                    .stencilStoreOp(VK_ATTACHMENT_STORE_OP_DONT_CARE)
                    .initialLayout(VK_IMAGE_LAYOUT_DEPTH_STENCIL_ATTACHMENT_OPTIMAL)
                    .finalLayout(VK_IMAGE_LAYOUT_DEPTH_STENCIL_ATTACHMENT_OPTIMAL);

            VkAttachmentReference.Buffer colorRef = VkAttachmentReference.calloc(1, stack)
                    .attachment(0)
                    .layout(VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL);
            VkAttachmentReference depthRef = VkAttachmentReference.calloc(stack)
                    .attachment(1)
                    .layout(VK_IMAGE_LAYOUT_DEPTH_STENCIL_ATTACHMENT_OPTIMAL);

            VkSubpassDescription.Buffer subpass = VkSubpassDescription.calloc(1, stack)
                    .pipelineBindPoint(VK_PIPELINE_BIND_POINT_GRAPHICS)
                    .colorAttachmentCount(1)
                    .pColorAttachments(colorRef)
                    .pDepthStencilAttachment(depthRef);

            VkSubpassDependency.Buffer dep = VkSubpassDependency.calloc(1, stack)
                    .srcSubpass(VK_SUBPASS_EXTERNAL)
                    .dstSubpass(0)
                    .srcStageMask(VK_PIPELINE_STAGE_COLOR_ATTACHMENT_OUTPUT_BIT
                            | VK_PIPELINE_STAGE_LATE_FRAGMENT_TESTS_BIT | VK_PIPELINE_STAGE_TRANSFER_BIT)
                    .srcAccessMask(VK_ACCESS_COLOR_ATTACHMENT_WRITE_BIT
                            | VK_ACCESS_DEPTH_STENCIL_ATTACHMENT_WRITE_BIT | VK_ACCESS_TRANSFER_READ_BIT)
                    .dstStageMask(VK_PIPELINE_STAGE_COLOR_ATTACHMENT_OUTPUT_BIT
                            | VK_PIPELINE_STAGE_EARLY_FRAGMENT_TESTS_BIT)
                    .dstAccessMask(VK_ACCESS_COLOR_ATTACHMENT_READ_BIT | VK_ACCESS_COLOR_ATTACHMENT_WRITE_BIT
                            | VK_ACCESS_DEPTH_STENCIL_ATTACHMENT_READ_BIT
                            | VK_ACCESS_DEPTH_STENCIL_ATTACHMENT_WRITE_BIT);

            VkRenderPassCreateInfo info = VkRenderPassCreateInfo.calloc(stack)
                    .sType$Default()
                    .pAttachments(attachments)
                    .pSubpasses(subpass)
                    .pDependencies(dep);
            LongBuffer pPass = stack.mallocLong(1);
            vkCheck(vkCreateRenderPass(ctx.device(), info, null, pPass), "vkCreateRenderPass(main)");
            return pPass.get(0);
        }
    }

    private long createPtGeomRenderPass() {
        try (MemoryStack stack = stackPush()) {
            VkAttachmentDescription.Buffer attachments = VkAttachmentDescription.calloc(4, stack);
            initColorAttachment(attachments.get(0), VK_FORMAT_R16G16B16A16_SFLOAT);
            initColorAttachment(attachments.get(1), VK_FORMAT_R8G8B8A8_UNORM);
            initColorAttachment(attachments.get(2), VK_FORMAT_R16G16B16A16_SFLOAT);
            attachments.get(3)
                    .format(depthFormat)
                    .samples(VK_SAMPLE_COUNT_1_BIT)
                    .loadOp(VK_ATTACHMENT_LOAD_OP_LOAD)
                    .storeOp(VK_ATTACHMENT_STORE_OP_STORE)
                    .stencilLoadOp(VK_ATTACHMENT_LOAD_OP_DONT_CARE)
                    .stencilStoreOp(VK_ATTACHMENT_STORE_OP_DONT_CARE)
                    .initialLayout(VK_IMAGE_LAYOUT_DEPTH_STENCIL_ATTACHMENT_OPTIMAL)
                    .finalLayout(VK_IMAGE_LAYOUT_DEPTH_STENCIL_ATTACHMENT_OPTIMAL);

            VkAttachmentReference.Buffer colorRefs = VkAttachmentReference.calloc(3, stack);
            colorRefs.get(0).attachment(0).layout(VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL);
            colorRefs.get(1).attachment(1).layout(VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL);
            colorRefs.get(2).attachment(2).layout(VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL);
            VkAttachmentReference depthRef = VkAttachmentReference.calloc(stack)
                    .attachment(3)
                    .layout(VK_IMAGE_LAYOUT_DEPTH_STENCIL_ATTACHMENT_OPTIMAL);

            VkSubpassDescription.Buffer subpass = VkSubpassDescription.calloc(1, stack)
                    .pipelineBindPoint(VK_PIPELINE_BIND_POINT_GRAPHICS)
                    .colorAttachmentCount(3)
                    .pColorAttachments(colorRefs)
                    .pDepthStencilAttachment(depthRef);

            VkSubpassDependency.Buffer dep = VkSubpassDependency.calloc(1, stack)
                    .srcSubpass(VK_SUBPASS_EXTERNAL)
                    .dstSubpass(0)
                    .srcStageMask(VK_PIPELINE_STAGE_COLOR_ATTACHMENT_OUTPUT_BIT
                            | VK_PIPELINE_STAGE_LATE_FRAGMENT_TESTS_BIT | VK_PIPELINE_STAGE_TRANSFER_BIT)
                    .srcAccessMask(VK_ACCESS_COLOR_ATTACHMENT_WRITE_BIT
                            | VK_ACCESS_DEPTH_STENCIL_ATTACHMENT_WRITE_BIT | VK_ACCESS_TRANSFER_WRITE_BIT)
                    .dstStageMask(VK_PIPELINE_STAGE_COLOR_ATTACHMENT_OUTPUT_BIT
                            | VK_PIPELINE_STAGE_EARLY_FRAGMENT_TESTS_BIT)
                    .dstAccessMask(VK_ACCESS_COLOR_ATTACHMENT_READ_BIT | VK_ACCESS_COLOR_ATTACHMENT_WRITE_BIT
                            | VK_ACCESS_DEPTH_STENCIL_ATTACHMENT_READ_BIT
                            | VK_ACCESS_DEPTH_STENCIL_ATTACHMENT_WRITE_BIT);

            VkRenderPassCreateInfo info = VkRenderPassCreateInfo.calloc(stack)
                    .sType$Default()
                    .pAttachments(attachments)
                    .pSubpasses(subpass)
                    .pDependencies(dep);
            LongBuffer pPass = stack.mallocLong(1);
            vkCheck(vkCreateRenderPass(ctx.device(), info, null, pPass), "vkCreateRenderPass(ptGeom)");
            return pPass.get(0);
        }
    }

    private long createSvgfTemporalRenderPass() {
        try (MemoryStack stack = stackPush()) {
            VkAttachmentDescription.Buffer attachments = VkAttachmentDescription.calloc(2, stack);
            initColorAttachment(attachments.get(0), VK_FORMAT_R16G16B16A16_SFLOAT);
            initColorAttachment(attachments.get(1), VK_FORMAT_R16G16B16A16_SFLOAT);

            VkAttachmentReference.Buffer colorRefs = VkAttachmentReference.calloc(2, stack);
            colorRefs.get(0).attachment(0).layout(VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL);
            colorRefs.get(1).attachment(1).layout(VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL);

            VkSubpassDescription.Buffer subpass = VkSubpassDescription.calloc(1, stack)
                    .pipelineBindPoint(VK_PIPELINE_BIND_POINT_GRAPHICS)
                    .colorAttachmentCount(2)
                    .pColorAttachments(colorRefs);

            VkSubpassDependency.Buffer dep = postDependency(stack);
            VkRenderPassCreateInfo info = VkRenderPassCreateInfo.calloc(stack)
                    .sType$Default()
                    .pAttachments(attachments)
                    .pSubpasses(subpass)
                    .pDependencies(dep);
            LongBuffer pPass = stack.mallocLong(1);
            vkCheck(vkCreateRenderPass(ctx.device(), info, null, pPass), "vkCreateRenderPass(svgfTemporal)");
            return pPass.get(0);
        }
    }

    private long createSvgfAtrousRenderPass() {
        return createSingleColorPostRenderPass(VK_FORMAT_R16G16B16A16_SFLOAT, "vkCreateRenderPass(svgfAtrous)");
    }

    private long createPostRenderPass() {
        return createSingleColorPostRenderPass(VK_FORMAT_R8G8B8A8_UNORM, "vkCreateRenderPass(post)");
    }

    private long createSingleColorPostRenderPass(int format, String label) {
        try (MemoryStack stack = stackPush()) {
            VkAttachmentDescription.Buffer color = VkAttachmentDescription.calloc(1, stack);
            initColorAttachment(color.get(0), format);

            VkAttachmentReference.Buffer colorRef = VkAttachmentReference.calloc(1, stack)
                    .attachment(0)
                    .layout(VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL);

            VkSubpassDescription.Buffer subpass = VkSubpassDescription.calloc(1, stack)
                    .pipelineBindPoint(VK_PIPELINE_BIND_POINT_GRAPHICS)
                    .colorAttachmentCount(1)
                    .pColorAttachments(colorRef);

            VkSubpassDependency.Buffer dep = postDependency(stack);
            VkRenderPassCreateInfo info = VkRenderPassCreateInfo.calloc(stack)
                    .sType$Default()
                    .pAttachments(color)
                    .pSubpasses(subpass)
                    .pDependencies(dep);
            LongBuffer pPass = stack.mallocLong(1);
            vkCheck(vkCreateRenderPass(ctx.device(), info, null, pPass), label);
            return pPass.get(0);
        }
    }

    private static void initColorAttachment(VkAttachmentDescription desc, int format) {
        desc.format(format)
                .samples(VK_SAMPLE_COUNT_1_BIT)
                .loadOp(VK_ATTACHMENT_LOAD_OP_LOAD)
                .storeOp(VK_ATTACHMENT_STORE_OP_STORE)
                .stencilLoadOp(VK_ATTACHMENT_LOAD_OP_DONT_CARE)
                .stencilStoreOp(VK_ATTACHMENT_STORE_OP_DONT_CARE)
                .initialLayout(VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL)
                .finalLayout(VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL);
    }

    private static VkSubpassDependency.Buffer postDependency(MemoryStack stack) {
        return VkSubpassDependency.calloc(1, stack)
                .srcSubpass(VK_SUBPASS_EXTERNAL)
                .dstSubpass(0)
                .srcStageMask(VK_PIPELINE_STAGE_COLOR_ATTACHMENT_OUTPUT_BIT | VK_PIPELINE_STAGE_FRAGMENT_SHADER_BIT)
                .srcAccessMask(VK_ACCESS_COLOR_ATTACHMENT_WRITE_BIT | VK_ACCESS_SHADER_READ_BIT)
                .dstStageMask(VK_PIPELINE_STAGE_COLOR_ATTACHMENT_OUTPUT_BIT | VK_PIPELINE_STAGE_FRAGMENT_SHADER_BIT)
                .dstAccessMask(VK_ACCESS_COLOR_ATTACHMENT_READ_BIT | VK_ACCESS_COLOR_ATTACHMENT_WRITE_BIT
                        | VK_ACCESS_SHADER_READ_BIT);
    }
}

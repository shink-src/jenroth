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
 * Full 4:3 offscreen render target (color + depth) plus FSR 3 Native AA history and RCAS intermediate targets.
 */
final class VulkanOffscreenTarget implements AutoCloseable {
    private final VulkanContext _ctx;
    private int _width = 0;
    private int _height = 0;
    private final int _depthFormat;

    private long _mainRenderPass = VK_NULL_HANDLE;
    private long _postRenderPass = VK_NULL_HANDLE;

    private VulkanContext.AllocatedImage _color;
    private VulkanContext.AllocatedImage _depth;
    private long _mainFramebuffer = VK_NULL_HANDLE;

    private final VulkanContext.AllocatedImage[] _history = new VulkanContext.AllocatedImage[2];
    private final long[] _historyFramebuffers = new long[2];
    private int _historyWriteIndex = 0;
    private boolean _historyValid = false;

    VulkanOffscreenTarget(VulkanContext ctx, int width, int height) {
        _ctx = ctx;
        _depthFormat = ctx.findDepthFormat();
        _mainRenderPass = createMainRenderPass();
        _postRenderPass = createPostRenderPass();
        recreate(width, height);
    }

    @Override
    public void close() {
        destroyTargets();
        if (_mainRenderPass != VK_NULL_HANDLE) {
            vkDestroyRenderPass(_ctx.device(), _mainRenderPass, null);
            _mainRenderPass = VK_NULL_HANDLE;
        }
        if (_postRenderPass != VK_NULL_HANDLE) {
            vkDestroyRenderPass(_ctx.device(), _postRenderPass, null);
            _postRenderPass = VK_NULL_HANDLE;
        }
    }

    void recreate(int width, int height) {
        width = Math.max(1, width);
        height = Math.max(1, height);
        destroyTargets();
        _width = width;
        _height = height;

        int colorUsage = VK_IMAGE_USAGE_COLOR_ATTACHMENT_BIT | VK_IMAGE_USAGE_SAMPLED_BIT
                | VK_IMAGE_USAGE_TRANSFER_SRC_BIT | VK_IMAGE_USAGE_TRANSFER_DST_BIT;
        _color = _ctx.createImage(width, height, 1, 1, VK_FORMAT_R8G8B8A8_UNORM, colorUsage,
                VK_IMAGE_ASPECT_COLOR_BIT, VK_IMAGE_VIEW_TYPE_2D);

        int depthUsage = VK_IMAGE_USAGE_DEPTH_STENCIL_ATTACHMENT_BIT | VK_IMAGE_USAGE_SAMPLED_BIT;
        int depthAspect = (_depthFormat == VK_FORMAT_D24_UNORM_S8_UINT || _depthFormat == VK_FORMAT_D32_SFLOAT_S8_UINT)
                ? (VK_IMAGE_ASPECT_DEPTH_BIT | VK_IMAGE_ASPECT_STENCIL_BIT)
                : VK_IMAGE_ASPECT_DEPTH_BIT;
        _depth = _ctx.createImage(width, height, 1, 1, _depthFormat, depthUsage,
                depthAspect, VK_IMAGE_VIEW_TYPE_2D);
        // For sampling depth in shaders, we need a depth-only view when format has stencil.
        if (depthAspect != VK_IMAGE_ASPECT_DEPTH_BIT) {
            _depthSampleView = createDepthOnlyView(_depth.image, _depthFormat);
        } else {
            _depthSampleView = _depth.view;
        }

        for (int i = 0; i < 2; i++) {
            _history[i] = _ctx.createImage(width, height, 1, 1, VK_FORMAT_R8G8B8A8_UNORM, colorUsage,
                    VK_IMAGE_ASPECT_COLOR_BIT, VK_IMAGE_VIEW_TYPE_2D);
        }

        VkCommandBuffer cmd = _ctx.beginSingleTimeCommands();
        VulkanContext.transitionImageLayout(cmd, _color.image, _color.format, VK_IMAGE_LAYOUT_UNDEFINED,
                VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL, 0, 1, 0, 1, VK_IMAGE_ASPECT_COLOR_BIT);
        _color.layout = VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL;

        VulkanContext.transitionImageLayout(cmd, _depth.image, _depth.format, VK_IMAGE_LAYOUT_UNDEFINED,
                VK_IMAGE_LAYOUT_DEPTH_STENCIL_ATTACHMENT_OPTIMAL, 0, 1, 0, 1, depthAspect);
        _depth.layout = VK_IMAGE_LAYOUT_DEPTH_STENCIL_ATTACHMENT_OPTIMAL;

        for (int i = 0; i < 2; i++) {
            VulkanContext.transitionImageLayout(cmd, _history[i].image, _history[i].format, VK_IMAGE_LAYOUT_UNDEFINED,
                    VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL, 0, 1, 0, 1, VK_IMAGE_ASPECT_COLOR_BIT);
            _history[i].layout = VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL;
        }
        _ctx.endSingleTimeCommands(cmd);

        try (MemoryStack stack = stackPush()) {
            LongBuffer pFb = stack.mallocLong(1);
            VkFramebufferCreateInfo mainFbInfo = VkFramebufferCreateInfo.calloc(stack)
                    .sType$Default()
                    .renderPass(_mainRenderPass)
                    .pAttachments(stack.longs(_color.view, _depth.view))
                    .width(width)
                    .height(height)
                    .layers(1);
            vkCheck(vkCreateFramebuffer(_ctx.device(), mainFbInfo, null, pFb), "vkCreateFramebuffer(offscreen)");
            _mainFramebuffer = pFb.get(0);

            VkFramebufferCreateInfo colorFbInfo = VkFramebufferCreateInfo.calloc(stack)
                    .sType$Default()
                    .renderPass(_postRenderPass)
                    .pAttachments(stack.longs(_color.view))
                    .width(width)
                    .height(height)
                    .layers(1);
            vkCheck(vkCreateFramebuffer(_ctx.device(), colorFbInfo, null, pFb), "vkCreateFramebuffer(rcas)");
            _colorPostFramebuffer = pFb.get(0);

            for (int i = 0; i < 2; i++) {
                VkFramebufferCreateInfo histFbInfo = VkFramebufferCreateInfo.calloc(stack)
                        .sType$Default()
                        .renderPass(_postRenderPass)
                        .pAttachments(stack.longs(_history[i].view))
                        .width(width)
                        .height(height)
                        .layers(1);
                vkCheck(vkCreateFramebuffer(_ctx.device(), histFbInfo, null, pFb), "vkCreateFramebuffer(history)");
                _historyFramebuffers[i] = pFb.get(0);
            }
        }

        _historyValid = false;
        _historyWriteIndex = 0;
    }

    private long _depthSampleView = VK_NULL_HANDLE;
    private long _colorPostFramebuffer = VK_NULL_HANDLE;

    int width() {
        return _width;
    }

    int height() {
        return _height;
    }

    int depthFormat() {
        return _depthFormat;
    }

    int depthAspectMask() {
        return (_depthFormat == VK_FORMAT_D24_UNORM_S8_UINT || _depthFormat == VK_FORMAT_D32_SFLOAT_S8_UINT)
                ? (VK_IMAGE_ASPECT_DEPTH_BIT | VK_IMAGE_ASPECT_STENCIL_BIT)
                : VK_IMAGE_ASPECT_DEPTH_BIT;
    }

    long mainRenderPass() {
        return _mainRenderPass;
    }

    long postRenderPass() {
        return _postRenderPass;
    }

    long mainFramebuffer() {
        return _mainFramebuffer;
    }

    long colorPostFramebuffer() {
        return _colorPostFramebuffer;
    }

    VulkanContext.AllocatedImage color() {
        return _color;
    }

    VulkanContext.AllocatedImage depth() {
        return _depth;
    }

    long depthSampleView() {
        return _depthSampleView;
    }

    VulkanContext.AllocatedImage historyRead() {
        return _history[1 - _historyWriteIndex];
    }

    VulkanContext.AllocatedImage historyWrite() {
        return _history[_historyWriteIndex];
    }

    long historyWriteFramebuffer() {
        return _historyFramebuffers[_historyWriteIndex];
    }

    boolean isHistoryValid() {
        return _historyValid;
    }

    void markHistoryValidAndSwap() {
        _historyValid = true;
        _historyWriteIndex = 1 - _historyWriteIndex;
    }

    void resetHistory() {
        _historyValid = false;
    }

    private void destroyTargets() {
        if (_mainFramebuffer != VK_NULL_HANDLE) {
            vkDestroyFramebuffer(_ctx.device(), _mainFramebuffer, null);
            _mainFramebuffer = VK_NULL_HANDLE;
        }
        if (_colorPostFramebuffer != VK_NULL_HANDLE) {
            vkDestroyFramebuffer(_ctx.device(), _colorPostFramebuffer, null);
            _colorPostFramebuffer = VK_NULL_HANDLE;
        }
        for (int i = 0; i < 2; i++) {
            if (_historyFramebuffers[i] != VK_NULL_HANDLE) {
                vkDestroyFramebuffer(_ctx.device(), _historyFramebuffers[i], null);
                _historyFramebuffers[i] = VK_NULL_HANDLE;
            }
            _ctx.destroyImage(_history[i]);
            _history[i] = null;
        }
        if (_depthSampleView != VK_NULL_HANDLE && _depth != null && _depthSampleView != _depth.view) {
            vkDestroyImageView(_ctx.device(), _depthSampleView, null);
        }
        _depthSampleView = VK_NULL_HANDLE;
        _ctx.destroyImage(_depth);
        _depth = null;
        _ctx.destroyImage(_color);
        _color = null;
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
            vkCheck(vkCreateImageView(_ctx.device(), viewInfo, null, pView), "vkCreateImageView(depthSample)");
            return pView.get(0);
        }
    }

    private long createMainRenderPass() {
        try (MemoryStack stack = stackPush()) {
            VkAttachmentDescription.Buffer attachments = VkAttachmentDescription.calloc(2, stack);
            attachments.get(0)
                    .format(VK_FORMAT_R8G8B8A8_UNORM)
                    .samples(VK_SAMPLE_COUNT_1_BIT)
                    .loadOp(VK_ATTACHMENT_LOAD_OP_LOAD)
                    .storeOp(VK_ATTACHMENT_STORE_OP_STORE)
                    .stencilLoadOp(VK_ATTACHMENT_LOAD_OP_DONT_CARE)
                    .stencilStoreOp(VK_ATTACHMENT_STORE_OP_DONT_CARE)
                    .initialLayout(VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL)
                    .finalLayout(VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL);
            attachments.get(1)
                    .format(_depthFormat)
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
            vkCheck(vkCreateRenderPass(_ctx.device(), info, null, pPass), "vkCreateRenderPass(main)");
            return pPass.get(0);
        }
    }

    private long createPostRenderPass() {
        try (MemoryStack stack = stackPush()) {
            VkAttachmentDescription.Buffer color = VkAttachmentDescription.calloc(1, stack)
                    .format(VK_FORMAT_R8G8B8A8_UNORM)
                    .samples(VK_SAMPLE_COUNT_1_BIT)
                    .loadOp(VK_ATTACHMENT_LOAD_OP_LOAD)
                    .storeOp(VK_ATTACHMENT_STORE_OP_STORE)
                    .stencilLoadOp(VK_ATTACHMENT_LOAD_OP_DONT_CARE)
                    .stencilStoreOp(VK_ATTACHMENT_STORE_OP_DONT_CARE)
                    .initialLayout(VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL)
                    .finalLayout(VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL);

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
                    .srcStageMask(VK_PIPELINE_STAGE_COLOR_ATTACHMENT_OUTPUT_BIT | VK_PIPELINE_STAGE_FRAGMENT_SHADER_BIT)
                    .srcAccessMask(VK_ACCESS_COLOR_ATTACHMENT_WRITE_BIT | VK_ACCESS_SHADER_READ_BIT)
                    .dstStageMask(VK_PIPELINE_STAGE_COLOR_ATTACHMENT_OUTPUT_BIT | VK_PIPELINE_STAGE_FRAGMENT_SHADER_BIT)
                    .dstAccessMask(VK_ACCESS_COLOR_ATTACHMENT_READ_BIT | VK_ACCESS_COLOR_ATTACHMENT_WRITE_BIT
                            | VK_ACCESS_SHADER_READ_BIT);

            VkRenderPassCreateInfo info = VkRenderPassCreateInfo.calloc(stack)
                    .sType$Default()
                    .pAttachments(color)
                    .pSubpasses(subpass)
                    .pDependencies(dep);
            LongBuffer pPass = stack.mallocLong(1);
            vkCheck(vkCreateRenderPass(_ctx.device(), info, null, pPass), "vkCreateRenderPass(post)");
            return pPass.get(0);
        }
    }
}

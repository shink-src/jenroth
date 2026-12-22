package org.jenroth.engine.graphics.renderer;

import static org.lwjgl.system.MemoryStack.stackPush;
import static org.lwjgl.vulkan.VK10.*;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;

import org.lwjgl.system.MemoryStack;
import org.lwjgl.vulkan.VkCommandBuffer;
import org.lwjgl.vulkan.VkDescriptorImageInfo;
import org.lwjgl.vulkan.VkRect2D;
import org.lwjgl.vulkan.VkRenderPassBeginInfo;
import org.lwjgl.vulkan.VkViewport;
import org.lwjgl.vulkan.VkWriteDescriptorSet;
import org.jenroth.library.image.RgbaImage;

import imgui.ImDrawData;
import imgui.ImGui;
import imgui.ImGuiIO;
import imgui.ImGuiStyle;
import imgui.ImVec4;
import imgui.flag.ImGuiCol;
import imgui.flag.ImGuiConfigFlags;
import imgui.type.ImInt;

/**
 * Lightweight ImGui renderer targeting the Vulkan swapchain overlay render pass.
 */
final class VulkanImGui implements AutoCloseable {
    private final VulkanContext _ctx;
    private final VulkanPipelines _pipelines;
    private VulkanContext.AllocatedImage _fontImage;
    private long _lastTimeNs = System.nanoTime();
    private boolean _initialized = false;

    VulkanImGui(VulkanContext ctx, VulkanPipelines pipelines) {
        _ctx = ctx;
        _pipelines = pipelines;
        init();
    }

    private void init() {
        ImGui.createContext();
        ImGuiIO io = ImGui.getIO();
        io.setIniFilename(null);
        io.addConfigFlags(ImGuiConfigFlags.NavEnableKeyboard);
        io.addConfigFlags(ImGuiConfigFlags.NavEnableGamepad);
        io.addConfigFlags(ImGuiConfigFlags.DockingEnable);
        io.addConfigFlags(ImGuiConfigFlags.NoMouseCursorChange);

        ImGuiStyle style = ImGui.getStyle();
        style.setColor(ImGuiCol.Text, 1.00f, 1.00f, 1.00f, 1.00f);
        style.setColor(ImGuiCol.TextDisabled, 0.50f, 0.50f, 0.50f, 1.00f);
        style.setColor(ImGuiCol.WindowBg, 0.06f, 0.06f, 0.06f, 0.94f);
        style.setColor(ImGuiCol.ChildBg, 1.00f, 1.00f, 1.00f, 0.00f);
        style.setColor(ImGuiCol.PopupBg, 0.08f, 0.08f, 0.08f, 0.94f);
        style.setColor(ImGuiCol.Border, 0.43f, 0.43f, 0.50f, 0.50f);
        style.setColor(ImGuiCol.BorderShadow, 0.00f, 0.00f, 0.00f, 0.00f);
        style.setColor(ImGuiCol.FrameBg, 0.20f, 0.21f, 0.22f, 0.54f);
        style.setColor(ImGuiCol.FrameBgHovered, 0.40f, 0.40f, 0.40f, 0.40f);
        style.setColor(ImGuiCol.FrameBgActive, 0.18f, 0.18f, 0.18f, 0.67f);
        style.setColor(ImGuiCol.TitleBg, 0.04f, 0.04f, 0.04f, 1.00f);
        style.setColor(ImGuiCol.TitleBgActive, 0.29f, 0.29f, 0.29f, 1.00f);
        style.setColor(ImGuiCol.TitleBgCollapsed, 0.00f, 0.00f, 0.00f, 0.51f);
        style.setColor(ImGuiCol.MenuBarBg, 0.14f, 0.14f, 0.14f, 1.00f);
        style.setColor(ImGuiCol.ScrollbarBg, 0.02f, 0.02f, 0.02f, 0.53f);
        style.setColor(ImGuiCol.ScrollbarGrab, 0.31f, 0.31f, 0.31f, 1.00f);
        style.setColor(ImGuiCol.ScrollbarGrabHovered, 0.41f, 0.41f, 0.41f, 1.00f);
        style.setColor(ImGuiCol.ScrollbarGrabActive, 0.51f, 0.51f, 0.51f, 1.00f);
        style.setColor(ImGuiCol.CheckMark, 0.94f, 0.94f, 0.94f, 1.00f);
        style.setColor(ImGuiCol.SliderGrab, 0.51f, 0.51f, 0.51f, 1.00f);
        style.setColor(ImGuiCol.SliderGrabActive, 0.86f, 0.86f, 0.86f, 1.00f);
        style.setColor(ImGuiCol.Button, 0.44f, 0.44f, 0.44f, 0.40f);
        style.setColor(ImGuiCol.ButtonHovered, 0.46f, 0.47f, 0.48f, 1.00f);
        style.setColor(ImGuiCol.ButtonActive, 0.42f, 0.42f, 0.42f, 1.00f);
        style.setColor(ImGuiCol.Header, 0.70f, 0.70f, 0.70f, 0.31f);
        style.setColor(ImGuiCol.HeaderHovered, 0.70f, 0.70f, 0.70f, 0.80f);
        style.setColor(ImGuiCol.HeaderActive, 0.48f, 0.50f, 0.52f, 1.00f);
        style.setColor(ImGuiCol.Separator, 0.43f, 0.43f, 0.50f, 0.50f);
        style.setColor(ImGuiCol.SeparatorHovered, 0.72f, 0.72f, 0.72f, 0.78f);
        style.setColor(ImGuiCol.SeparatorActive, 0.51f, 0.51f, 0.51f, 1.00f);
        style.setColor(ImGuiCol.ResizeGrip, 0.91f, 0.91f, 0.91f, 0.25f);
        style.setColor(ImGuiCol.ResizeGripHovered, 0.81f, 0.81f, 0.81f, 0.67f);
        style.setColor(ImGuiCol.ResizeGripActive, 0.46f, 0.47f, 0.48f, 0.95f);
        style.setColor(ImGuiCol.Tab, 0.20f, 0.21f, 0.22f, 0.86f);
        style.setColor(ImGuiCol.TabHovered, 0.40f, 0.40f, 0.40f, 0.80f);
        style.setColor(ImGuiCol.TabActive, 0.29f, 0.29f, 0.29f, 1.00f);
        style.setColor(ImGuiCol.NavHighlight, 0.46f, 0.47f, 0.48f, 1.00f);
        style.setColor(ImGuiCol.NavWindowingHighlight, 1.00f, 1.00f, 1.00f, 0.70f);

        ImInt w = new ImInt();
        ImInt h = new ImInt();
        ByteBuffer pixels = io.getFonts().getTexDataAsRGBA32(w, h);
        RgbaImage atlas = RgbaImage.uninitialized(w.get(), h.get());
        pixels.duplicate().order(ByteOrder.nativeOrder()).asIntBuffer().get(atlas.pixels());
        _fontImage = _ctx.createTexture2D(atlas);
        io.getFonts().setTexID(_fontImage.view);
        _initialized = true;
    }

    @Override
    public void close() {
        if (!_initialized)
            return;
        _ctx.destroyImage(_fontImage);
        _fontImage = null;
        ImGui.destroyContext();
        _initialized = false;
    }

    void newFrame(int displayWidth, int displayHeight) {
        ImGuiIO io = ImGui.getIO();
        io.setDisplaySize(Math.max(1, displayWidth), Math.max(1, displayHeight));
        io.setDisplayFramebufferScale(1.0f, 1.0f);
        long now = System.nanoTime();
        float dt = Math.max(1.0f / 1000.0f, (now - _lastTimeNs) / 1_000_000_000.0f);
        _lastTimeNs = now;
        io.setDeltaTime(dt);
        ImGui.newFrame();
    }

    void render(VkCommandBuffer cmd, VulkanSwapchain swapchain, int imageIndex, VulkanDynamicArena arena,
            ImDrawData drawData) {
        int fbW = swapchain.width();
        int fbH = swapchain.height();

        try (MemoryStack stack = stackPush()) {
            VkRenderPassBeginInfo begin = VkRenderPassBeginInfo.calloc(stack)
                    .sType$Default()
                    .renderPass(swapchain.overlayRenderPass())
                    .framebuffer(swapchain.framebuffer(imageIndex));
            begin.renderArea().offset().set(0, 0);
            begin.renderArea().extent().set(fbW, fbH);
            vkCmdBeginRenderPass(cmd, begin, VK_SUBPASS_CONTENTS_INLINE);

            if (drawData != null && drawData.getCmdListsCount() > 0) {
                vkCmdBindPipeline(cmd, VK_PIPELINE_BIND_POINT_GRAPHICS, _pipelines.imgui.pipeline());

                VkViewport.Buffer viewport = VkViewport.calloc(1, stack)
                        .x(0.0f).y(0.0f).width((float) fbW).height((float) fbH)
                        .minDepth(0.0f).maxDepth(1.0f);
                vkCmdSetViewport(cmd, 0, viewport);

                float scaleX = 2.0f / Math.max(1.0f, drawData.getDisplaySizeX());
                float scaleY = 2.0f / Math.max(1.0f, drawData.getDisplaySizeY());
                float transX = -1.0f - drawData.getDisplayPosX() * scaleX;
                float transY = -1.0f - drawData.getDisplayPosY() * scaleY;
                FloatBuffer pc = stack.floats(scaleX, scaleY, transX, transY);
                vkCmdPushConstants(cmd, _pipelines.imgui.pipelineLayout(), VK_SHADER_STAGE_VERTEX_BIT, 0, pc);

                long fontSet = arena.allocateDescriptorSet(_pipelines.imgui.descriptorSetLayout());
                VkDescriptorImageInfo.Buffer imgInfo = VkDescriptorImageInfo.calloc(1, stack)
                        .imageLayout(VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL)
                        .imageView(_fontImage.view)
                        .sampler(_ctx.linearClampSampler());
                VkWriteDescriptorSet.Buffer write = VkWriteDescriptorSet.calloc(1, stack)
                        .sType$Default()
                        .dstSet(fontSet)
                        .dstBinding(0)
                        .descriptorCount(1)
                        .descriptorType(VK_DESCRIPTOR_TYPE_COMBINED_IMAGE_SAMPLER)
                        .pImageInfo(imgInfo);
                vkUpdateDescriptorSets(_ctx.device(), write, null);
                vkCmdBindDescriptorSets(cmd, VK_PIPELINE_BIND_POINT_GRAPHICS, _pipelines.imgui.pipelineLayout(), 0,
                        stack.longs(fontSet), null);

                float clipOffX = drawData.getDisplayPosX();
                float clipOffY = drawData.getDisplayPosY();
                VkRect2D.Buffer scissor = VkRect2D.calloc(1, stack);
                ImVec4 clipRect = new ImVec4();

                for (int listIdx = 0; listIdx < drawData.getCmdListsCount(); listIdx++) {
                    ByteBuffer vtxData = drawData.getCmdListVtxBufferData(listIdx);
                    ByteBuffer idxData = drawData.getCmdListIdxBufferData(listIdx);
                    int vtxBytes = vtxData.remaining();
                    int idxBytes = idxData.remaining();
                    if (vtxBytes == 0 || idxBytes == 0)
                        continue;

                    VulkanDynamicArena.Allocation vtxAlloc = arena.allocateVertices(vtxBytes);
                    ByteBuffer vtxDst = vtxAlloc.bytes().duplicate();
                    vtxDst.position((int) vtxAlloc.offset());
                    vtxDst.put(vtxData.duplicate());

                    VulkanDynamicArena.Allocation idxAlloc = arena.allocateVertices(idxBytes);
                    ByteBuffer idxDst = idxAlloc.bytes().duplicate();
                    idxDst.position((int) idxAlloc.offset());
                    idxDst.put(idxData.duplicate());

                    vkCmdBindVertexBuffers(cmd, 0, stack.longs(vtxAlloc.buffer()), stack.longs(vtxAlloc.offset()));
                    vkCmdBindIndexBuffer(cmd, idxAlloc.buffer(), idxAlloc.offset(),
                            ImDrawData.sizeOfImDrawIdx() == 2 ? VK_INDEX_TYPE_UINT16 : VK_INDEX_TYPE_UINT32);

                    int cmdCount = drawData.getCmdListCmdBufferSize(listIdx);
                    for (int cmdIdx = 0; cmdIdx < cmdCount; cmdIdx++) {
                        drawData.getCmdListCmdBufferClipRect(clipRect, listIdx, cmdIdx);
                        int x0 = Math.max(0, (int) (clipRect.x - clipOffX));
                        int y0 = Math.max(0, (int) (clipRect.y - clipOffY));
                        int x1 = Math.min(fbW, (int) (clipRect.z - clipOffX));
                        int y1 = Math.min(fbH, (int) (clipRect.w - clipOffY));
                        if (x1 <= x0 || y1 <= y0)
                            continue;

                        scissor.offset().set(x0, y0);
                        scissor.extent().set(x1 - x0, y1 - y0);
                        vkCmdSetScissor(cmd, 0, scissor);

                        int elemCount = drawData.getCmdListCmdBufferElemCount(listIdx, cmdIdx);
                        if (elemCount == 0)
                            continue;
                        int idxOffset = drawData.getCmdListCmdBufferIdxOffset(listIdx, cmdIdx);
                        int vtxOffset = drawData.getCmdListCmdBufferVtxOffset(listIdx, cmdIdx);
                        vkCmdDrawIndexed(cmd, elemCount, 1, idxOffset, vtxOffset, 0);
                    }
                }
            }

            vkCmdEndRenderPass(cmd);
            swapchain.setImageLayout(imageIndex, VulkanContext.VK_IMAGE_LAYOUT_PRESENT_SRC_KHR);
        }
    }
}

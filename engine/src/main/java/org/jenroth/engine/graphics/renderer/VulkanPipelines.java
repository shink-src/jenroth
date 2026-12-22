package org.jenroth.engine.graphics.renderer;

import static org.lwjgl.system.MemoryStack.stackPush;
import static org.lwjgl.vulkan.VK10.*;
import static org.jenroth.engine.graphics.renderer.VulkanCheck.vkCheck;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.LongBuffer;
import java.util.ArrayList;
import java.util.List;

import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.vulkan.VkDescriptorSetLayoutBinding;
import org.lwjgl.vulkan.VkDescriptorSetLayoutCreateInfo;
import org.lwjgl.vulkan.VkGraphicsPipelineCreateInfo;
import org.lwjgl.vulkan.VkPipelineColorBlendAttachmentState;
import org.lwjgl.vulkan.VkPipelineColorBlendStateCreateInfo;
import org.lwjgl.vulkan.VkPipelineDepthStencilStateCreateInfo;
import org.lwjgl.vulkan.VkPipelineDynamicStateCreateInfo;
import org.lwjgl.vulkan.VkPipelineInputAssemblyStateCreateInfo;
import org.lwjgl.vulkan.VkPipelineLayoutCreateInfo;
import org.lwjgl.vulkan.VkPipelineMultisampleStateCreateInfo;
import org.lwjgl.vulkan.VkPipelineRasterizationStateCreateInfo;
import org.lwjgl.vulkan.VkPipelineShaderStageCreateInfo;
import org.lwjgl.vulkan.VkPipelineVertexInputStateCreateInfo;
import org.lwjgl.vulkan.VkPipelineViewportStateCreateInfo;
import org.lwjgl.vulkan.VkPushConstantRange;
import org.lwjgl.vulkan.VkShaderModuleCreateInfo;
import org.lwjgl.vulkan.VkVertexInputAttributeDescription;
import org.lwjgl.vulkan.VkVertexInputBindingDescription;
import org.jenroth.utility.OeException;

/**
 * Loads precompiled SPIR-V shaders and creates descriptor set layouts, pipeline layouts, and graphics pipelines.
 */
final class VulkanPipelines implements AutoCloseable {
    record PipelineBundle(long descriptorSetLayout, long pipelineLayout, long pipeline) {}

    private final VulkanContext _ctx;
    private final List<Long> _pipelines = new ArrayList<>();
    private final List<Long> _pipelineLayouts = new ArrayList<>();
    private final List<Long> _descriptorSetLayouts = new ArrayList<>();

    final PipelineBundle terrain;
    final long terrainWireframe;
    final PipelineBundle outbuild;
    final long outbuildWireframe;
    final PipelineBundle bsp;
    final long bspWireframe;
    final PipelineBundle decal;
    final PipelineBundle forceper;
    final PipelineBundle billboardAlpha;
    final long billboardAdditive;
    final PipelineBundle twod;
    final PipelineBundle text;
    final PipelineBundle lines;
    final PipelineBundle fsrTaa;
    final PipelineBundle fsrRcas;
    final PipelineBundle imgui;

    VulkanPipelines(VulkanContext ctx, long mainRenderPass, long postRenderPass, long overlayRenderPass) {
        _ctx = ctx;

        long ubo2ArrayLayout = createSetLayout(
                new int[] {VK_DESCRIPTOR_TYPE_UNIFORM_BUFFER, VK_DESCRIPTOR_TYPE_COMBINED_IMAGE_SAMPLER,
                        VK_DESCRIPTOR_TYPE_COMBINED_IMAGE_SAMPLER},
                new int[] {VK_SHADER_STAGE_VERTEX_BIT | VK_SHADER_STAGE_FRAGMENT_BIT,
                        VK_SHADER_STAGE_FRAGMENT_BIT, VK_SHADER_STAGE_FRAGMENT_BIT});
        long ubo1SamplerLayout = createSetLayout(
                new int[] {VK_DESCRIPTOR_TYPE_UNIFORM_BUFFER, VK_DESCRIPTOR_TYPE_COMBINED_IMAGE_SAMPLER},
                new int[] {VK_SHADER_STAGE_VERTEX_BIT | VK_SHADER_STAGE_FRAGMENT_BIT,
                        VK_SHADER_STAGE_FRAGMENT_BIT});
        long uboOnlyLayout = createSetLayout(
                new int[] {VK_DESCRIPTOR_TYPE_UNIFORM_BUFFER},
                new int[] {VK_SHADER_STAGE_VERTEX_BIT | VK_SHADER_STAGE_FRAGMENT_BIT});
        long taaLayout = createSetLayout(
                new int[] {VK_DESCRIPTOR_TYPE_UNIFORM_BUFFER, VK_DESCRIPTOR_TYPE_COMBINED_IMAGE_SAMPLER,
                        VK_DESCRIPTOR_TYPE_COMBINED_IMAGE_SAMPLER, VK_DESCRIPTOR_TYPE_COMBINED_IMAGE_SAMPLER},
                new int[] {VK_SHADER_STAGE_FRAGMENT_BIT, VK_SHADER_STAGE_FRAGMENT_BIT,
                        VK_SHADER_STAGE_FRAGMENT_BIT, VK_SHADER_STAGE_FRAGMENT_BIT});
        long rcasLayout = createSetLayout(
                new int[] {VK_DESCRIPTOR_TYPE_UNIFORM_BUFFER, VK_DESCRIPTOR_TYPE_COMBINED_IMAGE_SAMPLER},
                new int[] {VK_SHADER_STAGE_FRAGMENT_BIT, VK_SHADER_STAGE_FRAGMENT_BIT});
        long imguiLayout = createSetLayout(
                new int[] {VK_DESCRIPTOR_TYPE_COMBINED_IMAGE_SAMPLER},
                new int[] {VK_SHADER_STAGE_FRAGMENT_BIT});

        long terrainPipeLayout = createPipelineLayout(ubo2ArrayLayout, 0, 0);
        long outbuildPipeLayout = createPipelineLayout(ubo1SamplerLayout, 0, 0);
        long bspPipeLayout = createPipelineLayout(ubo1SamplerLayout, 0, 0);
        long decalPipeLayout = createPipelineLayout(ubo1SamplerLayout, 0, 0);
        long forceperPipeLayout = createPipelineLayout(ubo1SamplerLayout, 0, 0);
        long billboardPipeLayout = createPipelineLayout(ubo2ArrayLayout, 0, 0);
        long twodPipeLayout = createPipelineLayout(ubo2ArrayLayout, 0, 0);
        long textPipeLayout = createPipelineLayout(ubo1SamplerLayout, 0, 0);
        long linesPipeLayout = createPipelineLayout(uboOnlyLayout, 0, 0);
        long taaPipeLayout = createPipelineLayout(taaLayout, 0, 0);
        long rcasPipeLayout = createPipelineLayout(rcasLayout, 0, 0);
        long imguiPipeLayout = createPipelineLayout(imguiLayout, VK_SHADER_STAGE_VERTEX_BIT, 16);

        int[] shaderVertex = OpenGLShaderParams.ShaderVertex.LAYOUT;
        terrain = new PipelineBundle(ubo2ArrayLayout, terrainPipeLayout,
                createPipeline(mainRenderPass, terrainPipeLayout, "terrain", shaderVertex,
                        VK_PRIMITIVE_TOPOLOGY_TRIANGLE_LIST, VK_POLYGON_MODE_FILL, VK_CULL_MODE_BACK_BIT,
                        true, true, BlendMode.ALPHA));
        terrainWireframe = ctx.supportsFillModeNonSolid()
                ? createPipeline(mainRenderPass, terrainPipeLayout, "terrain", shaderVertex,
                        VK_PRIMITIVE_TOPOLOGY_TRIANGLE_LIST, VK_POLYGON_MODE_LINE, VK_CULL_MODE_BACK_BIT,
                        true, true, BlendMode.ALPHA)
                : terrain.pipeline;

        outbuild = new PipelineBundle(ubo1SamplerLayout, outbuildPipeLayout,
                createPipeline(mainRenderPass, outbuildPipeLayout, "outbuild", shaderVertex,
                        VK_PRIMITIVE_TOPOLOGY_TRIANGLE_LIST, VK_POLYGON_MODE_FILL, VK_CULL_MODE_BACK_BIT,
                        true, true, BlendMode.ALPHA));
        outbuildWireframe = ctx.supportsFillModeNonSolid()
                ? createPipeline(mainRenderPass, outbuildPipeLayout, "outbuild", shaderVertex,
                        VK_PRIMITIVE_TOPOLOGY_TRIANGLE_LIST, VK_POLYGON_MODE_LINE, VK_CULL_MODE_BACK_BIT,
                        true, true, BlendMode.ALPHA)
                : outbuild.pipeline;

        bsp = new PipelineBundle(ubo1SamplerLayout, bspPipeLayout,
                createPipeline(mainRenderPass, bspPipeLayout, "bsp", shaderVertex,
                        VK_PRIMITIVE_TOPOLOGY_TRIANGLE_LIST, VK_POLYGON_MODE_FILL, VK_CULL_MODE_BACK_BIT,
                        true, true, BlendMode.NONE));
        bspWireframe = ctx.supportsFillModeNonSolid()
                ? createPipeline(mainRenderPass, bspPipeLayout, "bsp", shaderVertex,
                        VK_PRIMITIVE_TOPOLOGY_TRIANGLE_LIST, VK_POLYGON_MODE_LINE, VK_CULL_MODE_BACK_BIT,
                        true, true, BlendMode.NONE)
                : bsp.pipeline;

        decal = new PipelineBundle(ubo1SamplerLayout, decalPipeLayout,
                createPipeline(mainRenderPass, decalPipeLayout, "decal", OpenGLShaderParams.DecalVertex.LAYOUT,
                        VK_PRIMITIVE_TOPOLOGY_TRIANGLE_LIST, VK_POLYGON_MODE_FILL, VK_CULL_MODE_NONE,
                        true, false, BlendMode.ADDITIVE));

        forceper = new PipelineBundle(ubo1SamplerLayout, forceperPipeLayout,
                createPipeline(mainRenderPass, forceperPipeLayout, "forceper", OpenGLShaderParams.ForcePerVertex.LAYOUT,
                        VK_PRIMITIVE_TOPOLOGY_TRIANGLE_LIST, VK_POLYGON_MODE_FILL, VK_CULL_MODE_NONE,
                        true, false, BlendMode.ALPHA));

        billboardAlpha = new PipelineBundle(ubo2ArrayLayout, billboardPipeLayout,
                createPipeline(mainRenderPass, billboardPipeLayout, "billboard",
                        OpenGLShaderParams.BillboardVertex.LAYOUT,
                        VK_PRIMITIVE_TOPOLOGY_TRIANGLE_LIST, VK_POLYGON_MODE_FILL, VK_CULL_MODE_NONE,
                        true, false, BlendMode.ALPHA));
        billboardAdditive = createPipeline(mainRenderPass, billboardPipeLayout, "billboard",
                OpenGLShaderParams.BillboardVertex.LAYOUT,
                VK_PRIMITIVE_TOPOLOGY_TRIANGLE_LIST, VK_POLYGON_MODE_FILL, VK_CULL_MODE_NONE,
                true, false, BlendMode.ADDITIVE);

        twod = new PipelineBundle(ubo2ArrayLayout, twodPipeLayout,
                createPipeline(mainRenderPass, twodPipeLayout, "twod", OpenGLShaderParams.TwoDVertex.LAYOUT,
                        VK_PRIMITIVE_TOPOLOGY_TRIANGLE_LIST, VK_POLYGON_MODE_FILL, VK_CULL_MODE_NONE,
                        false, false, BlendMode.ALPHA));

        text = new PipelineBundle(ubo1SamplerLayout, textPipeLayout,
                createPipeline(mainRenderPass, textPipeLayout, "text", OpenGLShaderParams.TextVertex.LAYOUT,
                        VK_PRIMITIVE_TOPOLOGY_TRIANGLE_LIST, VK_POLYGON_MODE_FILL, VK_CULL_MODE_NONE,
                        false, false, BlendMode.ALPHA));

        lines = new PipelineBundle(uboOnlyLayout, linesPipeLayout,
                createPipeline(mainRenderPass, linesPipeLayout, "lines", OpenGLShaderParams.LineVertex.LAYOUT,
                        VK_PRIMITIVE_TOPOLOGY_LINE_LIST, VK_POLYGON_MODE_FILL, VK_CULL_MODE_NONE,
                        false, false, BlendMode.ALPHA));

        fsrTaa = new PipelineBundle(taaLayout, taaPipeLayout,
                createFullscreenPipeline(postRenderPass, taaPipeLayout, "fsr_taa"));
        fsrRcas = new PipelineBundle(rcasLayout, rcasPipeLayout,
                createFullscreenPipeline(postRenderPass, rcasPipeLayout, "fsr_rcas"));

        imgui = new PipelineBundle(imguiLayout, imguiPipeLayout,
                createImGuiPipeline(overlayRenderPass, imguiPipeLayout));
    }

    @Override
    public void close() {
        for (long p : _pipelines)
            vkDestroyPipeline(_ctx.device(), p, null);
        _pipelines.clear();
        for (long pl : _pipelineLayouts)
            vkDestroyPipelineLayout(_ctx.device(), pl, null);
        _pipelineLayouts.clear();
        for (long dsl : _descriptorSetLayouts)
            vkDestroyDescriptorSetLayout(_ctx.device(), dsl, null);
        _descriptorSetLayouts.clear();
    }

    private enum BlendMode {
        NONE,
        ALPHA,
        ADDITIVE
    }

    private long createSetLayout(int[] types, int[] stages) {
        try (MemoryStack stack = stackPush()) {
            VkDescriptorSetLayoutBinding.Buffer bindings = VkDescriptorSetLayoutBinding.calloc(types.length, stack);
            for (int i = 0; i < types.length; i++) {
                bindings.get(i)
                        .binding(i)
                        .descriptorType(types[i])
                        .descriptorCount(1)
                        .stageFlags(stages[i]);
            }
            VkDescriptorSetLayoutCreateInfo info = VkDescriptorSetLayoutCreateInfo.calloc(stack)
                    .sType$Default()
                    .pBindings(bindings);
            LongBuffer pLayout = stack.mallocLong(1);
            vkCheck(vkCreateDescriptorSetLayout(_ctx.device(), info, null, pLayout), "vkCreateDescriptorSetLayout");
            long layout = pLayout.get(0);
            _descriptorSetLayouts.add(layout);
            return layout;
        }
    }

    private long createPipelineLayout(long setLayout, int pushStage, int pushSize) {
        try (MemoryStack stack = stackPush()) {
            VkPushConstantRange.Buffer push = null;
            if (pushSize > 0) {
                push = VkPushConstantRange.calloc(1, stack)
                        .stageFlags(pushStage)
                        .offset(0)
                        .size(pushSize);
            }
            VkPipelineLayoutCreateInfo info = VkPipelineLayoutCreateInfo.calloc(stack)
                    .sType$Default()
                    .pSetLayouts(stack.longs(setLayout))
                    .pPushConstantRanges(push);
            LongBuffer pLayout = stack.mallocLong(1);
            vkCheck(vkCreatePipelineLayout(_ctx.device(), info, null, pLayout), "vkCreatePipelineLayout");
            long layout = pLayout.get(0);
            _pipelineLayouts.add(layout);
            return layout;
        }
    }

    private long createPipeline(long renderPass, long pipelineLayout, String shaderName, int[] vertexLayout,
            int topology, int polygonMode, int cullMode, boolean depthTest, boolean depthWrite, BlendMode blend) {
        long vert = loadShaderModule(shaderName + ".vert.spv");
        long frag = loadShaderModule(shaderName + ".frag.spv");
        try (MemoryStack stack = stackPush()) {
            int stride = 0;
            for (int count : vertexLayout)
                stride += count * Float.BYTES;

            VkVertexInputBindingDescription.Buffer binding = VkVertexInputBindingDescription.calloc(1, stack)
                    .binding(0)
                    .stride(stride)
                    .inputRate(VK_VERTEX_INPUT_RATE_VERTEX);

            VkVertexInputAttributeDescription.Buffer attrs =
                    VkVertexInputAttributeDescription.calloc(vertexLayout.length, stack);
            int offset = 0;
            for (int i = 0; i < vertexLayout.length; i++) {
                int format = switch (vertexLayout[i]) {
                    case 1 -> VK_FORMAT_R32_SFLOAT;
                    case 2 -> VK_FORMAT_R32G32_SFLOAT;
                    case 3 -> VK_FORMAT_R32G32B32_SFLOAT;
                    case 4 -> VK_FORMAT_R32G32B32A32_SFLOAT;
                    default -> throw new IllegalArgumentException("Unsupported attribute width: " + vertexLayout[i]);
                };
                attrs.get(i).location(i).binding(0).format(format).offset(offset);
                offset += vertexLayout[i] * Float.BYTES;
            }

            VkPipelineVertexInputStateCreateInfo vertexInput = VkPipelineVertexInputStateCreateInfo.calloc(stack)
                    .sType$Default()
                    .pVertexBindingDescriptions(binding)
                    .pVertexAttributeDescriptions(attrs);

            return buildGraphicsPipeline(stack, renderPass, pipelineLayout, vert, frag, vertexInput,
                    topology, polygonMode, cullMode, depthTest, depthWrite, blend);
        } finally {
            vkDestroyShaderModule(_ctx.device(), vert, null);
            vkDestroyShaderModule(_ctx.device(), frag, null);
        }
    }

    private long createFullscreenPipeline(long renderPass, long pipelineLayout, String fragName) {
        long vert = loadShaderModule("fullscreen.vert.spv");
        long frag = loadShaderModule(fragName + ".frag.spv");
        try (MemoryStack stack = stackPush()) {
            VkPipelineVertexInputStateCreateInfo vertexInput = VkPipelineVertexInputStateCreateInfo.calloc(stack)
                    .sType$Default();
            return buildGraphicsPipeline(stack, renderPass, pipelineLayout, vert, frag, vertexInput,
                    VK_PRIMITIVE_TOPOLOGY_TRIANGLE_LIST, VK_POLYGON_MODE_FILL, VK_CULL_MODE_NONE,
                    false, false, BlendMode.NONE);
        } finally {
            vkDestroyShaderModule(_ctx.device(), vert, null);
            vkDestroyShaderModule(_ctx.device(), frag, null);
        }
    }

    private long createImGuiPipeline(long renderPass, long pipelineLayout) {
        long vert = loadShaderModule("imgui.vert.spv");
        long frag = loadShaderModule("imgui.frag.spv");
        try (MemoryStack stack = stackPush()) {
            VkVertexInputBindingDescription.Buffer binding = VkVertexInputBindingDescription.calloc(1, stack)
                    .binding(0)
                    .stride(20) // vec2 pos (8) + vec2 uv (8) + u32 color (4)
                    .inputRate(VK_VERTEX_INPUT_RATE_VERTEX);
            VkVertexInputAttributeDescription.Buffer attrs = VkVertexInputAttributeDescription.calloc(3, stack);
            attrs.get(0).location(0).binding(0).format(VK_FORMAT_R32G32_SFLOAT).offset(0);
            attrs.get(1).location(1).binding(0).format(VK_FORMAT_R32G32_SFLOAT).offset(8);
            attrs.get(2).location(2).binding(0).format(VK_FORMAT_R8G8B8A8_UNORM).offset(16);

            VkPipelineVertexInputStateCreateInfo vertexInput = VkPipelineVertexInputStateCreateInfo.calloc(stack)
                    .sType$Default()
                    .pVertexBindingDescriptions(binding)
                    .pVertexAttributeDescriptions(attrs);
            return buildGraphicsPipeline(stack, renderPass, pipelineLayout, vert, frag, vertexInput,
                    VK_PRIMITIVE_TOPOLOGY_TRIANGLE_LIST, VK_POLYGON_MODE_FILL, VK_CULL_MODE_NONE,
                    false, false, BlendMode.ALPHA);
        } finally {
            vkDestroyShaderModule(_ctx.device(), vert, null);
            vkDestroyShaderModule(_ctx.device(), frag, null);
        }
    }

    private long buildGraphicsPipeline(MemoryStack stack, long renderPass, long pipelineLayout, long vert, long frag,
            VkPipelineVertexInputStateCreateInfo vertexInput, int topology, int polygonMode, int cullMode,
            boolean depthTest, boolean depthWrite, BlendMode blend) {
        VkPipelineShaderStageCreateInfo.Buffer stages = VkPipelineShaderStageCreateInfo.calloc(2, stack);
        stages.get(0).sType$Default().stage(VK_SHADER_STAGE_VERTEX_BIT).module(vert).pName(stack.UTF8("main"));
        stages.get(1).sType$Default().stage(VK_SHADER_STAGE_FRAGMENT_BIT).module(frag).pName(stack.UTF8("main"));

        VkPipelineInputAssemblyStateCreateInfo inputAssembly = VkPipelineInputAssemblyStateCreateInfo.calloc(stack)
                .sType$Default()
                .topology(topology);

        VkPipelineViewportStateCreateInfo viewportState = VkPipelineViewportStateCreateInfo.calloc(stack)
                .sType$Default()
                .viewportCount(1)
                .scissorCount(1);

        VkPipelineRasterizationStateCreateInfo raster = VkPipelineRasterizationStateCreateInfo.calloc(stack)
                .sType$Default()
                .polygonMode(polygonMode)
                .lineWidth(1.0f)
                .cullMode(cullMode)
                .frontFace(VK_FRONT_FACE_COUNTER_CLOCKWISE);

        VkPipelineMultisampleStateCreateInfo multisample = VkPipelineMultisampleStateCreateInfo.calloc(stack)
                .sType$Default()
                .rasterizationSamples(VK_SAMPLE_COUNT_1_BIT);

        VkPipelineDepthStencilStateCreateInfo depthStencil = VkPipelineDepthStencilStateCreateInfo.calloc(stack)
                .sType$Default()
                .depthTestEnable(depthTest)
                .depthWriteEnable(depthWrite)
                .depthCompareOp(VK_COMPARE_OP_LESS_OR_EQUAL);

        VkPipelineColorBlendAttachmentState.Buffer colorAttachment =
                VkPipelineColorBlendAttachmentState.calloc(1, stack)
                        .colorWriteMask(VK_COLOR_COMPONENT_R_BIT | VK_COLOR_COMPONENT_G_BIT
                                | VK_COLOR_COMPONENT_B_BIT | VK_COLOR_COMPONENT_A_BIT);
        switch (blend) {
            case NONE -> colorAttachment.blendEnable(false);
            case ALPHA -> colorAttachment
                    .blendEnable(true)
                    .srcColorBlendFactor(VK_BLEND_FACTOR_SRC_ALPHA)
                    .dstColorBlendFactor(VK_BLEND_FACTOR_ONE_MINUS_SRC_ALPHA)
                    .colorBlendOp(VK_BLEND_OP_ADD)
                    .srcAlphaBlendFactor(VK_BLEND_FACTOR_ONE)
                    .dstAlphaBlendFactor(VK_BLEND_FACTOR_ONE_MINUS_SRC_ALPHA)
                    .alphaBlendOp(VK_BLEND_OP_ADD);
            case ADDITIVE -> colorAttachment
                    .blendEnable(true)
                    .srcColorBlendFactor(VK_BLEND_FACTOR_ONE)
                    .dstColorBlendFactor(VK_BLEND_FACTOR_ONE)
                    .colorBlendOp(VK_BLEND_OP_ADD)
                    .srcAlphaBlendFactor(VK_BLEND_FACTOR_ONE)
                    .dstAlphaBlendFactor(VK_BLEND_FACTOR_ONE)
                    .alphaBlendOp(VK_BLEND_OP_ADD);
        }

        VkPipelineColorBlendStateCreateInfo colorBlend = VkPipelineColorBlendStateCreateInfo.calloc(stack)
                .sType$Default()
                .pAttachments(colorAttachment);

        VkPipelineDynamicStateCreateInfo dynamicState = VkPipelineDynamicStateCreateInfo.calloc(stack)
                .sType$Default()
                .pDynamicStates(stack.ints(VK_DYNAMIC_STATE_VIEWPORT, VK_DYNAMIC_STATE_SCISSOR));

        VkGraphicsPipelineCreateInfo.Buffer createInfo = VkGraphicsPipelineCreateInfo.calloc(1, stack)
                .sType$Default()
                .pStages(stages)
                .pVertexInputState(vertexInput)
                .pInputAssemblyState(inputAssembly)
                .pViewportState(viewportState)
                .pRasterizationState(raster)
                .pMultisampleState(multisample)
                .pDepthStencilState(depthStencil)
                .pColorBlendState(colorBlend)
                .pDynamicState(dynamicState)
                .layout(pipelineLayout)
                .renderPass(renderPass)
                .subpass(0);

        LongBuffer pPipeline = stack.mallocLong(1);
        vkCheck(vkCreateGraphicsPipelines(_ctx.device(), VK_NULL_HANDLE, createInfo, null, pPipeline),
                "vkCreateGraphicsPipelines");
        long pipeline = pPipeline.get(0);
        _pipelines.add(pipeline);
        return pipeline;
    }

    private long loadShaderModule(String filename) {
        String path = "/shaders/vulkan/" + filename;
        byte[] bytes;
        try (InputStream in = VulkanPipelines.class.getResourceAsStream(path)) {
            if (in == null)
                throw new OeException("Missing Vulkan SPIR-V shader resource: {}", path);
            bytes = in.readAllBytes();
        } catch (IOException e) {
            throw new OeException(e, "Failed to read Vulkan SPIR-V shader resource: {}", path);
        }

        ByteBuffer code = MemoryUtil.memAlloc(bytes.length);
        try {
            code.put(bytes).flip();
            try (MemoryStack stack = stackPush()) {
                VkShaderModuleCreateInfo info = VkShaderModuleCreateInfo.calloc(stack)
                        .sType$Default()
                        .pCode(code);
                LongBuffer pModule = stack.mallocLong(1);
                vkCheck(vkCreateShaderModule(_ctx.device(), info, null, pModule),
                        "vkCreateShaderModule(" + filename + ")");
                return pModule.get(0);
            }
        } finally {
            MemoryUtil.memFree(code);
        }
    }
}

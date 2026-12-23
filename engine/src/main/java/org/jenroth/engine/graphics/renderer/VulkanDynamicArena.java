package org.jenroth.engine.graphics.renderer;

import static org.lwjgl.system.MemoryStack.stackPush;
import static org.lwjgl.system.MemoryUtil.memByteBuffer;
import static org.lwjgl.vulkan.KHRAccelerationStructure.VK_DESCRIPTOR_TYPE_ACCELERATION_STRUCTURE_KHR;
import static org.lwjgl.vulkan.VK10.*;
import static org.jenroth.engine.graphics.renderer.VulkanCheck.vkCheck;

import java.nio.ByteBuffer;
import java.nio.LongBuffer;
import java.util.ArrayList;
import java.util.List;

import org.lwjgl.system.MemoryStack;
import org.lwjgl.vulkan.VkDescriptorPoolCreateInfo;
import org.lwjgl.vulkan.VkDescriptorPoolSize;
import org.lwjgl.vulkan.VkDescriptorSetAllocateInfo;

/**
 * Per-frame host-visible ring buffers for dynamic vertices/indices/uniforms and a resettable descriptor pool.
 */
final class VulkanDynamicArena implements AutoCloseable {
    record Allocation(long buffer, long offset, ByteBuffer bytes) {}

    private static final long INITIAL_VERTEX_BYTES = 16L * 1024 * 1024;
    private static final long INITIAL_UNIFORM_BYTES = 4L * 1024 * 1024;
    private static final int MAX_DESCRIPTOR_SETS = 8192;
    private static final int MAX_UNIFORM_DESCRIPTORS = 8192;
    private static final int MAX_SAMPLER_DESCRIPTORS = 16384;
    private static final int MAX_ACCEL_DESCRIPTORS = 4096;
    private static final int MAX_STORAGE_DESCRIPTORS = 4096;

    private final VulkanContext ctx;
    private final long uboAlign;

    private VulkanContext.AllocatedBuffer vertexBuffer;
    private ByteBuffer vertexMapped;
    private long vertexOffset = 0;

    private VulkanContext.AllocatedBuffer uniformBuffer;
    private ByteBuffer uniformMapped;
    private long uniformOffset = 0;

    private long descriptorPool = VK_NULL_HANDLE;
    private final List<VulkanContext.AllocatedBuffer> retiredBuffers = new ArrayList<>();

    VulkanDynamicArena(VulkanContext ctx) {
        this.ctx = ctx;
        uboAlign = Math.max(1L, ctx.minUniformBufferOffsetAlignment());
        vertexBuffer = createMappedVertexBuffer(INITIAL_VERTEX_BYTES);
        vertexMapped = memByteBuffer(vertexBuffer.mappedAddress(), (int) vertexBuffer.size());
        uniformBuffer = createMappedUniformBuffer(INITIAL_UNIFORM_BYTES);
        uniformMapped = memByteBuffer(uniformBuffer.mappedAddress(), (int) uniformBuffer.size());
        descriptorPool = createDescriptorPool();
    }

    @Override
    public void close() {
        retireCleanup();
        if (vertexBuffer != null) {
            ctx.destroyBuffer(vertexBuffer);
            vertexBuffer = null;
        }
        if (uniformBuffer != null) {
            ctx.destroyBuffer(uniformBuffer);
            uniformBuffer = null;
        }
        if (descriptorPool != VK_NULL_HANDLE) {
            vkDestroyDescriptorPool(ctx.device(), descriptorPool, null);
            descriptorPool = VK_NULL_HANDLE;
        }
    }

    void reset() {
        retireCleanup();
        vertexOffset = 0;
        uniformOffset = 0;
        vkCheck(vkResetDescriptorPool(ctx.device(), descriptorPool, 0), "vkResetDescriptorPool");
    }

    Allocation allocateVertices(int sizeBytes) {
        long aligned = alignUp(vertexOffset, 16);
        if (aligned + sizeBytes > vertexBuffer.size()) {
            long nextSize = Math.max(vertexBuffer.size() * 2, alignUp(sizeBytes, 1024 * 1024));
            retiredBuffers.add(vertexBuffer);
            vertexBuffer = createMappedVertexBuffer(nextSize);
            vertexMapped = memByteBuffer(vertexBuffer.mappedAddress(), (int) vertexBuffer.size());
            aligned = 0;
        }
        vertexOffset = aligned + sizeBytes;
        return new Allocation(vertexBuffer.buffer(), aligned, vertexMapped);
    }

    Allocation allocateUniform(int sizeBytes) {
        long aligned = alignUp(uniformOffset, uboAlign);
        if (aligned + sizeBytes > uniformBuffer.size()) {
            long nextSize = Math.max(uniformBuffer.size() * 2, alignUp(sizeBytes, 1024 * 1024));
            retiredBuffers.add(uniformBuffer);
            uniformBuffer = createMappedUniformBuffer(nextSize);
            uniformMapped = memByteBuffer(uniformBuffer.mappedAddress(), (int) uniformBuffer.size());
            aligned = 0;
        }
        uniformOffset = aligned + sizeBytes;
        return new Allocation(uniformBuffer.buffer(), aligned, uniformMapped);
    }

    long allocateDescriptorSet(long layout) {
        try (MemoryStack stack = stackPush()) {
            VkDescriptorSetAllocateInfo info = VkDescriptorSetAllocateInfo.calloc(stack)
                    .sType$Default()
                    .descriptorPool(descriptorPool)
                    .pSetLayouts(stack.longs(layout));
            LongBuffer pSet = stack.mallocLong(1);
            int res = vkAllocateDescriptorSets(ctx.device(), info, pSet);
            vkCheck(res, "vkAllocateDescriptorSets");
            return pSet.get(0);
        }
    }

    private void retireCleanup() {
        for (VulkanContext.AllocatedBuffer buffer : retiredBuffers)
            ctx.destroyBuffer(buffer);
        retiredBuffers.clear();
    }

    private VulkanContext.AllocatedBuffer createMappedVertexBuffer(long size) {
        return ctx.createBuffer(size,
                VK_BUFFER_USAGE_VERTEX_BUFFER_BIT | VK_BUFFER_USAGE_INDEX_BUFFER_BIT,
                VK_MEMORY_PROPERTY_HOST_VISIBLE_BIT | VK_MEMORY_PROPERTY_HOST_COHERENT_BIT,
                true);
    }

    private VulkanContext.AllocatedBuffer createMappedUniformBuffer(long size) {
        return ctx.createBuffer(size,
                VK_BUFFER_USAGE_UNIFORM_BUFFER_BIT,
                VK_MEMORY_PROPERTY_HOST_VISIBLE_BIT | VK_MEMORY_PROPERTY_HOST_COHERENT_BIT,
                true);
    }

    private long createDescriptorPool() {
        try (MemoryStack stack = stackPush()) {
            VkDescriptorPoolSize.Buffer sizes;
            if (ctx.supportsRayTracing()) {
                sizes = VkDescriptorPoolSize.calloc(4, stack);
                sizes.get(0).type(VK_DESCRIPTOR_TYPE_UNIFORM_BUFFER).descriptorCount(MAX_UNIFORM_DESCRIPTORS);
                sizes.get(1).type(VK_DESCRIPTOR_TYPE_COMBINED_IMAGE_SAMPLER).descriptorCount(MAX_SAMPLER_DESCRIPTORS);
                sizes.get(2).type(VK_DESCRIPTOR_TYPE_ACCELERATION_STRUCTURE_KHR)
                        .descriptorCount(MAX_ACCEL_DESCRIPTORS);
                sizes.get(3).type(VK_DESCRIPTOR_TYPE_STORAGE_BUFFER).descriptorCount(MAX_STORAGE_DESCRIPTORS);
            } else {
                sizes = VkDescriptorPoolSize.calloc(2, stack);
                sizes.get(0).type(VK_DESCRIPTOR_TYPE_UNIFORM_BUFFER).descriptorCount(MAX_UNIFORM_DESCRIPTORS);
                sizes.get(1).type(VK_DESCRIPTOR_TYPE_COMBINED_IMAGE_SAMPLER).descriptorCount(MAX_SAMPLER_DESCRIPTORS);
            }

            VkDescriptorPoolCreateInfo info = VkDescriptorPoolCreateInfo.calloc(stack)
                    .sType$Default()
                    .maxSets(MAX_DESCRIPTOR_SETS)
                    .pPoolSizes(sizes);
            LongBuffer pPool = stack.mallocLong(1);
            vkCheck(vkCreateDescriptorPool(ctx.device(), info, null, pPool), "vkCreateDescriptorPool");
            return pPool.get(0);
        }
    }

    private static long alignUp(long value, long alignment) {
        return (value + alignment - 1) & ~(alignment - 1);
    }
}

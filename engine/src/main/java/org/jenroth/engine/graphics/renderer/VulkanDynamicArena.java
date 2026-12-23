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

    private final VulkanContext _ctx;
    private final long _uboAlign;

    private VulkanContext.AllocatedBuffer _vertexBuffer;
    private ByteBuffer _vertexMapped;
    private long _vertexOffset = 0;

    private VulkanContext.AllocatedBuffer _uniformBuffer;
    private ByteBuffer _uniformMapped;
    private long _uniformOffset = 0;

    private long _descriptorPool = VK_NULL_HANDLE;
    private final List<VulkanContext.AllocatedBuffer> _retiredBuffers = new ArrayList<>();

    VulkanDynamicArena(VulkanContext ctx) {
        _ctx = ctx;
        _uboAlign = Math.max(1L, ctx.minUniformBufferOffsetAlignment());
        _vertexBuffer = createMappedVertexBuffer(INITIAL_VERTEX_BYTES);
        _vertexMapped = memByteBuffer(_vertexBuffer.mappedAddress(), (int) _vertexBuffer.size());
        _uniformBuffer = createMappedUniformBuffer(INITIAL_UNIFORM_BYTES);
        _uniformMapped = memByteBuffer(_uniformBuffer.mappedAddress(), (int) _uniformBuffer.size());
        _descriptorPool = createDescriptorPool();
    }

    @Override
    public void close() {
        retireCleanup();
        if (_vertexBuffer != null) {
            _ctx.destroyBuffer(_vertexBuffer);
            _vertexBuffer = null;
        }
        if (_uniformBuffer != null) {
            _ctx.destroyBuffer(_uniformBuffer);
            _uniformBuffer = null;
        }
        if (_descriptorPool != VK_NULL_HANDLE) {
            vkDestroyDescriptorPool(_ctx.device(), _descriptorPool, null);
            _descriptorPool = VK_NULL_HANDLE;
        }
    }

    void reset() {
        retireCleanup();
        _vertexOffset = 0;
        _uniformOffset = 0;
        vkCheck(vkResetDescriptorPool(_ctx.device(), _descriptorPool, 0), "vkResetDescriptorPool");
    }

    Allocation allocateVertices(int sizeBytes) {
        long aligned = alignUp(_vertexOffset, 16);
        if (aligned + sizeBytes > _vertexBuffer.size()) {
            long nextSize = Math.max(_vertexBuffer.size() * 2, alignUp(sizeBytes, 1024 * 1024));
            _retiredBuffers.add(_vertexBuffer);
            _vertexBuffer = createMappedVertexBuffer(nextSize);
            _vertexMapped = memByteBuffer(_vertexBuffer.mappedAddress(), (int) _vertexBuffer.size());
            aligned = 0;
        }
        _vertexOffset = aligned + sizeBytes;
        return new Allocation(_vertexBuffer.buffer(), aligned, _vertexMapped);
    }

    Allocation allocateUniform(int sizeBytes) {
        long aligned = alignUp(_uniformOffset, _uboAlign);
        if (aligned + sizeBytes > _uniformBuffer.size()) {
            long nextSize = Math.max(_uniformBuffer.size() * 2, alignUp(sizeBytes, 1024 * 1024));
            _retiredBuffers.add(_uniformBuffer);
            _uniformBuffer = createMappedUniformBuffer(nextSize);
            _uniformMapped = memByteBuffer(_uniformBuffer.mappedAddress(), (int) _uniformBuffer.size());
            aligned = 0;
        }
        _uniformOffset = aligned + sizeBytes;
        return new Allocation(_uniformBuffer.buffer(), aligned, _uniformMapped);
    }

    long allocateDescriptorSet(long layout) {
        try (MemoryStack stack = stackPush()) {
            VkDescriptorSetAllocateInfo info = VkDescriptorSetAllocateInfo.calloc(stack)
                    .sType$Default()
                    .descriptorPool(_descriptorPool)
                    .pSetLayouts(stack.longs(layout));
            LongBuffer pSet = stack.mallocLong(1);
            int res = vkAllocateDescriptorSets(_ctx.device(), info, pSet);
            vkCheck(res, "vkAllocateDescriptorSets");
            return pSet.get(0);
        }
    }

    private void retireCleanup() {
        for (VulkanContext.AllocatedBuffer buffer : _retiredBuffers)
            _ctx.destroyBuffer(buffer);
        _retiredBuffers.clear();
    }

    private VulkanContext.AllocatedBuffer createMappedVertexBuffer(long size) {
        return _ctx.createBuffer(size,
                VK_BUFFER_USAGE_VERTEX_BUFFER_BIT | VK_BUFFER_USAGE_INDEX_BUFFER_BIT,
                VK_MEMORY_PROPERTY_HOST_VISIBLE_BIT | VK_MEMORY_PROPERTY_HOST_COHERENT_BIT,
                true);
    }

    private VulkanContext.AllocatedBuffer createMappedUniformBuffer(long size) {
        return _ctx.createBuffer(size,
                VK_BUFFER_USAGE_UNIFORM_BUFFER_BIT,
                VK_MEMORY_PROPERTY_HOST_VISIBLE_BIT | VK_MEMORY_PROPERTY_HOST_COHERENT_BIT,
                true);
    }

    private long createDescriptorPool() {
        try (MemoryStack stack = stackPush()) {
            VkDescriptorPoolSize.Buffer sizes;
            if (_ctx.supportsRayTracing()) {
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
            vkCheck(vkCreateDescriptorPool(_ctx.device(), info, null, pPool), "vkCreateDescriptorPool");
            return pPool.get(0);
        }
    }

    private static long alignUp(long value, long alignment) {
        return (value + alignment - 1) & ~(alignment - 1);
    }
}

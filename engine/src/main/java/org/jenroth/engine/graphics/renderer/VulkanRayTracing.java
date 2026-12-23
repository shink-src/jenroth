package org.jenroth.engine.graphics.renderer;

import static org.lwjgl.system.MemoryStack.stackPush;
import static org.lwjgl.vulkan.KHRAccelerationStructure.*;
import static org.lwjgl.vulkan.VK10.*;
import static org.lwjgl.vulkan.VK12.VK_BUFFER_USAGE_SHADER_DEVICE_ADDRESS_BIT;
import static org.jenroth.engine.AssetsManager.assets;
import static org.jenroth.engine.graphics.renderer.VulkanCheck.vkCheck;
import static org.jenroth.library.logger.Logger.MM_INFO;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.nio.LongBuffer;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.vulkan.VkAccelerationStructureBuildGeometryInfoKHR;
import org.lwjgl.vulkan.VkAccelerationStructureBuildRangeInfoKHR;
import org.lwjgl.vulkan.VkAccelerationStructureBuildSizesInfoKHR;
import org.lwjgl.vulkan.VkAccelerationStructureCreateInfoKHR;
import org.lwjgl.vulkan.VkAccelerationStructureDeviceAddressInfoKHR;
import org.lwjgl.vulkan.VkAccelerationStructureGeometryKHR;
import org.lwjgl.vulkan.VkAccelerationStructureInstanceKHR;
import org.lwjgl.vulkan.VkCommandBuffer;
import org.lwjgl.vulkan.VkMemoryBarrier;
import org.jenroth.engine.data.TileData;
import org.jenroth.engine.data.TileFlag;
import org.jenroth.engine.graphics.BLVDoor;
import org.jenroth.engine.graphics.BLVFace;
import org.jenroth.engine.graphics.BSPModel;
import org.jenroth.engine.graphics.FaceAttribute;
import org.jenroth.engine.graphics.GraphicsImage;
import org.jenroth.engine.graphics.IndoorLocation;
import org.jenroth.engine.graphics.OutdoorLocation;
import org.jenroth.library.color.Colorf;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.library.geometry.Vec3f;
import org.jenroth.library.image.RgbaImage;

/**
 * Manages hardware-accelerated Vulkan acceleration structures (BLAS/TLAS) and per-triangle
 * material/normal SSBO data for {@code VK_KHR_ray_query} inline ray tracing.
 */
final class VulkanRayTracing implements AutoCloseable {
    record SceneHandle(long tlasHandle, long triBuffer, long triBufferSize) {}

    private record Blas(long handle, long deviceAddress, VulkanContext.AllocatedBuffer storage, int triangleCount) {}
    private record Tlas(long handle, VulkanContext.AllocatedBuffer storage) {}
    private record RetiredResources(long frameNumber, List<Blas> blases, List<Tlas> tlases,
            List<VulkanContext.AllocatedBuffer> buffers) {}

    private static final int RT_TRI_BYTES = 32; // vec4 albedoFlags + vec4 normalEmit
    private static final Colorf DEFAULT_AVG_COLOR = new Colorf(0.55f, 0.55f, 0.55f);

    private final VulkanContext _ctx;
    private final Deque<RetiredResources> _retired = new ArrayDeque<>();
    private final Map<String, Colorf> _avgColorCache = new HashMap<>();

    // Fallback 1-degenerate-triangle scene so descriptor writes always receive valid handles.
    private final Blas _dummyBlas;
    private final Tlas _dummyTlas;
    private final VulkanContext.AllocatedBuffer _dummyTriBuffer;
    private final SceneHandle _dummyScene;

    // Outdoor scene state (terrain + buildings).
    private boolean _outdoorBuilt = false;
    private Blas _outdoorTerrainBlas;
    private Blas _outdoorBuildingBlas;
    private Tlas _outdoorTlas;
    private VulkanContext.AllocatedBuffer _outdoorTriBuffer;
    private SceneHandle _outdoorScene;

    // Indoor scene state (static faces + dynamic doors).
    private boolean _indoorStaticBuilt = false;
    private Blas _indoorStaticBlas;
    private ByteBuffer _indoorStaticTriBytes;
    private int _indoorStaticTriCount = 0;
    private Set<Integer> _indoorDoorFaceIds = new HashSet<>();
    private Blas _indoorDoorBlas;
    private Tlas _indoorTlas;
    private VulkanContext.AllocatedBuffer _indoorTriBuffer;
    private SceneHandle _indoorScene;
    private long _lastDoorHash = Long.MIN_VALUE;

    VulkanRayTracing(VulkanContext ctx) {
        _ctx = ctx;
        float[] dummyPos = {0.0f, 0.0f, -100000.0f, 0.001f, 0.0f, -100000.0f, 0.0f, 0.001f, -100000.0f};
        _dummyBlas = buildBlas(dummyPos, 1);
        _dummyTlas = buildTlas(List.of(_dummyBlas), new int[] {0});
        ByteBuffer dummyTri = ByteBuffer.allocate(RT_TRI_BYTES).order(ByteOrder.LITTLE_ENDIAN);
        putTri(dummyTri, 0, DEFAULT_AVG_COLOR, 0.0f, 0.0f, 0.0f, 1.0f, 0.0f);
        dummyTri.flip();
        _dummyTriBuffer = _ctx.createDeviceLocalBuffer(dummyTri, VK_BUFFER_USAGE_STORAGE_BUFFER_BIT);
        _dummyScene = new SceneHandle(_dummyTlas.handle, _dummyTriBuffer.buffer(), _dummyTriBuffer.size());
    }

    SceneHandle outdoorScene() {
        return _outdoorScene != null ? _outdoorScene : _dummyScene;
    }

    SceneHandle indoorScene() {
        return _indoorScene != null ? _indoorScene : _dummyScene;
    }

    void ensureOutdoorScene(OpenGLShaderParams.ShaderVertex[] terrainVerts, OutdoorLocation outdoor) {
        if (_outdoorBuilt || outdoor == null)
            return;

        FloatArrayBuilder terrainPos = new FloatArrayBuilder(terrainVerts != null ? terrainVerts.length * 3 : 0);
        TriArrayBuilder terrainTris = new TriArrayBuilder(terrainVerts != null ? terrainVerts.length / 3 : 0);
        if (terrainVerts != null) {
            int triCount = terrainVerts.length / 3;
            for (int t = 0; t < triCount; t++) {
                int base = t * 3;
                OpenGLShaderParams.ShaderVertex v0 = terrainVerts[base];
                OpenGLShaderParams.ShaderVertex v1 = terrainVerts[base + 1];
                OpenGLShaderParams.ShaderVertex v2 = terrainVerts[base + 2];
                terrainPos.addVec3(v0.pos);
                terrainPos.addVec3(v1.pos);
                terrainPos.addVec3(v2.pos);

                int quadIdx = base / 6;
                int gx = quadIdx % 127;
                int gy = quadIdx / 127;
                boolean isWater = (((int) v0.attribs) & 0x1) != 0;
                Colorf avg = isWater ? new Colorf(0.12f, 0.28f, 0.42f) : terrainTileColor(outdoor, gx, gy);
                terrainTris.add(avg, isWater ? 1.0f : 0.0f, v0.normal, 0.0f);
            }
        }

        FloatArrayBuilder bldgPos = new FloatArrayBuilder(4096);
        TriArrayBuilder bldgTris = new TriArrayBuilder(1024);
        for (BSPModel model : outdoor.pBModels) {
            for (int faceId : model.faces) {
                BLVFace face = outdoor.faces.get(faceId);
                appendFaceGeometry(outdoor.vertices, face, bldgPos, bldgTris);
            }
        }

        List<Blas> instances = new ArrayList<>(2);
        List<Integer> customIndices = new ArrayList<>(2);
        if (terrainTris.count > 0) {
            _outdoorTerrainBlas = buildBlas(terrainPos.toArray(), terrainTris.count);
            instances.add(_outdoorTerrainBlas);
            customIndices.add(0);
        }
        int bldgOffset = terrainTris.count;
        if (bldgTris.count > 0) {
            _outdoorBuildingBlas = buildBlas(bldgPos.toArray(), bldgTris.count);
            instances.add(_outdoorBuildingBlas);
            customIndices.add(bldgOffset);
        }

        if (instances.isEmpty()) {
            _outdoorScene = _dummyScene;
        } else {
            ByteBuffer combinedTris = ByteBuffer.allocate((terrainTris.count + bldgTris.count) * RT_TRI_BYTES)
                    .order(ByteOrder.LITTLE_ENDIAN);
            terrainTris.copyTo(combinedTris);
            bldgTris.copyTo(combinedTris);
            combinedTris.flip();
            _outdoorTriBuffer = _ctx.createDeviceLocalBuffer(combinedTris, VK_BUFFER_USAGE_STORAGE_BUFFER_BIT);
            _outdoorTlas = buildTlas(instances, toIntArray(customIndices));
            _outdoorScene = new SceneHandle(_outdoorTlas.handle, _outdoorTriBuffer.buffer(), _outdoorTriBuffer.size());
        }
        _outdoorBuilt = true;
        MM_INFO("Built outdoor RT acceleration structure (terrainTris={}, buildingTris={}).",
                terrainTris.count, bldgTris.count);
    }

    void ensureIndoorScene(IndoorLocation indoor, long currentFrame) {
        if (indoor == null)
            return;

        if (!_indoorStaticBuilt) {
            _indoorDoorFaceIds = new HashSet<>();
            for (BLVDoor door : indoor.doors) {
                for (int j = 0; j < door.numFaces; j++)
                    _indoorDoorFaceIds.add((int) door.pFaceIDs.get(j));
            }

            FloatArrayBuilder staticPos = new FloatArrayBuilder(8192);
            TriArrayBuilder staticTris = new TriArrayBuilder(2048);
            for (int faceId = 0; faceId < indoor.faces.size(); faceId++) {
                if (_indoorDoorFaceIds.contains(faceId))
                    continue;
                BLVFace face = indoor.faces.get(faceId);
                if (face.isPortal() || face.Indoor_sky())
                    continue;
                appendFaceGeometry(indoor.vertices, face, staticPos, staticTris);
            }

            if (staticTris.count > 0) {
                _indoorStaticBlas = buildBlas(staticPos.toArray(), staticTris.count);
                _indoorStaticTriCount = staticTris.count;
                _indoorStaticTriBytes = ByteBuffer.allocate(staticTris.count * RT_TRI_BYTES)
                        .order(ByteOrder.LITTLE_ENDIAN);
                staticTris.copyTo(_indoorStaticTriBytes);
                _indoorStaticTriBytes.flip();
            } else {
                _indoorStaticBlas = null;
                _indoorStaticTriCount = 0;
                _indoorStaticTriBytes = ByteBuffer.allocate(0).order(ByteOrder.LITTLE_ENDIAN);
            }
            _indoorStaticBuilt = true;
            _lastDoorHash = Long.MIN_VALUE;
        }

        long doorHash = computeDoorHash(indoor);
        if (_indoorTlas != null && doorHash == _lastDoorHash)
            return;

        List<Blas> oldBlas = new ArrayList<>(1);
        List<Tlas> oldTlas = new ArrayList<>(1);
        List<VulkanContext.AllocatedBuffer> oldBufs = new ArrayList<>(1);
        if (_indoorDoorBlas != null) {
            oldBlas.add(_indoorDoorBlas);
            _indoorDoorBlas = null;
        }
        if (_indoorTlas != null) {
            oldTlas.add(_indoorTlas);
            _indoorTlas = null;
        }
        if (_indoorTriBuffer != null) {
            oldBufs.add(_indoorTriBuffer);
            _indoorTriBuffer = null;
        }
        if (!oldBlas.isEmpty() || !oldTlas.isEmpty() || !oldBufs.isEmpty())
            _retired.addLast(new RetiredResources(currentFrame, oldBlas, oldTlas, oldBufs));

        FloatArrayBuilder doorPos = new FloatArrayBuilder(512);
        TriArrayBuilder doorTris = new TriArrayBuilder(128);
        for (int faceId : _indoorDoorFaceIds) {
            if (faceId < 0 || faceId >= indoor.faces.size())
                continue;
            BLVFace face = indoor.faces.get(faceId);
            if (face.isPortal() || face.Indoor_sky())
                continue;
            appendFaceGeometry(indoor.vertices, face, doorPos, doorTris);
        }

        List<Blas> instances = new ArrayList<>(2);
        List<Integer> customIndices = new ArrayList<>(2);
        if (_indoorStaticBlas != null) {
            instances.add(_indoorStaticBlas);
            customIndices.add(0);
        }
        if (doorTris.count > 0) {
            _indoorDoorBlas = buildBlas(doorPos.toArray(), doorTris.count);
            instances.add(_indoorDoorBlas);
            customIndices.add(_indoorStaticTriCount);
        }

        if (instances.isEmpty()) {
            _indoorScene = _dummyScene;
        } else {
            ByteBuffer combined = ByteBuffer.allocate((_indoorStaticTriCount + doorTris.count) * RT_TRI_BYTES)
                    .order(ByteOrder.LITTLE_ENDIAN);
            combined.put(_indoorStaticTriBytes.duplicate());
            doorTris.copyTo(combined);
            combined.flip();
            _indoorTriBuffer = _ctx.createDeviceLocalBuffer(combined, VK_BUFFER_USAGE_STORAGE_BUFFER_BIT);
            _indoorTlas = buildTlas(instances, toIntArray(customIndices));
            _indoorScene = new SceneHandle(_indoorTlas.handle, _indoorTriBuffer.buffer(), _indoorTriBuffer.size());
        }
        _lastDoorHash = doorHash;
    }

    /** Builds a standalone BLAS + TLAS + SSBO scene for unit/hardware tests. */
    SceneHandle buildTestScene(float[] positions, float[] normals, float[] albedos) {
        int triCount = positions.length / 9;
        Blas blas = buildBlas(positions, triCount);
        Tlas tlas = buildTlas(List.of(blas), new int[] {0});
        ByteBuffer tris = ByteBuffer.allocate(Math.max(1, triCount) * RT_TRI_BYTES).order(ByteOrder.LITTLE_ENDIAN);
        for (int i = 0; i < triCount; i++) {
            int nBase = i * 3;
            int aBase = i * 3;
            putTri(tris, i * RT_TRI_BYTES,
                    new Colorf(albedos[aBase], albedos[aBase + 1], albedos[aBase + 2]),
                    0.0f, normals[nBase], normals[nBase + 1], normals[nBase + 2], 0.0f);
        }
        tris.position(Math.max(1, triCount) * RT_TRI_BYTES);
        tris.flip();
        VulkanContext.AllocatedBuffer triBuf = _ctx.createDeviceLocalBuffer(tris, VK_BUFFER_USAGE_STORAGE_BUFFER_BIT);
        _retired.addLast(new RetiredResources(-1L, List.of(blas), List.of(tlas), List.of(triBuf)));
        return new SceneHandle(tlas.handle, triBuf.buffer(), triBuf.size());
    }

    void releaseOutdoor(long currentFrame) {
        List<Blas> blases = new ArrayList<>(2);
        List<Tlas> tlases = new ArrayList<>(1);
        List<VulkanContext.AllocatedBuffer> bufs = new ArrayList<>(1);
        if (_outdoorTerrainBlas != null) {
            blases.add(_outdoorTerrainBlas);
            _outdoorTerrainBlas = null;
        }
        if (_outdoorBuildingBlas != null) {
            blases.add(_outdoorBuildingBlas);
            _outdoorBuildingBlas = null;
        }
        if (_outdoorTlas != null) {
            tlases.add(_outdoorTlas);
            _outdoorTlas = null;
        }
        if (_outdoorTriBuffer != null) {
            bufs.add(_outdoorTriBuffer);
            _outdoorTriBuffer = null;
        }
        if (!blases.isEmpty() || !tlases.isEmpty() || !bufs.isEmpty())
            _retired.addLast(new RetiredResources(currentFrame, blases, tlases, bufs));
        _outdoorScene = null;
        _outdoorBuilt = false;
    }

    void releaseIndoor(long currentFrame) {
        List<Blas> blases = new ArrayList<>(2);
        List<Tlas> tlases = new ArrayList<>(1);
        List<VulkanContext.AllocatedBuffer> bufs = new ArrayList<>(1);
        if (_indoorStaticBlas != null) {
            blases.add(_indoorStaticBlas);
            _indoorStaticBlas = null;
        }
        if (_indoorDoorBlas != null) {
            blases.add(_indoorDoorBlas);
            _indoorDoorBlas = null;
        }
        if (_indoorTlas != null) {
            tlases.add(_indoorTlas);
            _indoorTlas = null;
        }
        if (_indoorTriBuffer != null) {
            bufs.add(_indoorTriBuffer);
            _indoorTriBuffer = null;
        }
        if (!blases.isEmpty() || !tlases.isEmpty() || !bufs.isEmpty())
            _retired.addLast(new RetiredResources(currentFrame, blases, tlases, bufs));
        _indoorScene = null;
        _indoorStaticBuilt = false;
        _indoorStaticTriBytes = null;
        _indoorStaticTriCount = 0;
        _indoorDoorFaceIds.clear();
        _lastDoorHash = Long.MIN_VALUE;
    }

    void flushDeferredDeletes(long currentFrame, boolean all) {
        while (!_retired.isEmpty()) {
            RetiredResources head = _retired.peekFirst();
            if (!all && (head.frameNumber < 0
                    || currentFrame - head.frameNumber < VulkanSwapchain.MAX_FRAMES_IN_FLIGHT)) {
                break;
            }
            _retired.removeFirst();
            destroyRetired(head);
        }
    }

    @Override
    public void close() {
        releaseOutdoor(Long.MAX_VALUE);
        releaseIndoor(Long.MAX_VALUE);
        flushDeferredDeletes(Long.MAX_VALUE, true);
        destroyTlas(_dummyTlas);
        destroyBlas(_dummyBlas);
        _ctx.destroyBuffer(_dummyTriBuffer);
    }

    private void destroyRetired(RetiredResources res) {
        for (Tlas t : res.tlases)
            destroyTlas(t);
        for (Blas b : res.blases)
            destroyBlas(b);
        for (VulkanContext.AllocatedBuffer buf : res.buffers)
            _ctx.destroyBuffer(buf);
    }

    private void destroyBlas(Blas blas) {
        if (blas == null)
            return;
        vkDestroyAccelerationStructureKHR(_ctx.device(), blas.handle, null);
        _ctx.destroyBuffer(blas.storage);
    }

    private void destroyTlas(Tlas tlas) {
        if (tlas == null)
            return;
        vkDestroyAccelerationStructureKHR(_ctx.device(), tlas.handle, null);
        _ctx.destroyBuffer(tlas.storage);
    }

    private Blas buildBlas(float[] positions, int triangleCount) {
        int vertexCount = triangleCount * 3;
        long vertexBytes = (long) vertexCount * 3 * Float.BYTES;
        VulkanContext.AllocatedBuffer vertexBuf = _ctx.createBuffer(vertexBytes,
                VK_BUFFER_USAGE_ACCELERATION_STRUCTURE_BUILD_INPUT_READ_ONLY_BIT_KHR
                        | VK_BUFFER_USAGE_SHADER_DEVICE_ADDRESS_BIT,
                VK_MEMORY_PROPERTY_HOST_VISIBLE_BIT | VK_MEMORY_PROPERTY_HOST_COHERENT_BIT,
                true, true);
        VulkanContext.AllocatedBuffer scratchBuf = null;
        try {
            FloatBuffer fb = MemoryUtil.memByteBuffer(vertexBuf.mappedAddress(), (int) vertexBytes)
                    .order(ByteOrder.nativeOrder()).asFloatBuffer();
            fb.put(positions, 0, vertexCount * 3);
            long vertexAddr = _ctx.getBufferDeviceAddress(vertexBuf.buffer());

            try (MemoryStack stack = stackPush()) {
                VkAccelerationStructureGeometryKHR.Buffer geom = VkAccelerationStructureGeometryKHR.calloc(1, stack)
                        .sType$Default()
                        .geometryType(VK_GEOMETRY_TYPE_TRIANGLES_KHR)
                        .flags(VK_GEOMETRY_OPAQUE_BIT_KHR);
                geom.geometry().triangles()
                        .sType$Default()
                        .vertexFormat(VK_FORMAT_R32G32B32_SFLOAT)
                        .vertexStride(3L * Float.BYTES)
                        .maxVertex(vertexCount - 1)
                        .indexType(VK_INDEX_TYPE_NONE_KHR);
                geom.geometry().triangles().vertexData().deviceAddress(vertexAddr);

                VkAccelerationStructureBuildGeometryInfoKHR buildInfo =
                        VkAccelerationStructureBuildGeometryInfoKHR.calloc(stack)
                                .sType$Default()
                                .type(VK_ACCELERATION_STRUCTURE_TYPE_BOTTOM_LEVEL_KHR)
                                .flags(VK_BUILD_ACCELERATION_STRUCTURE_PREFER_FAST_TRACE_BIT_KHR)
                                .mode(VK_BUILD_ACCELERATION_STRUCTURE_MODE_BUILD_KHR)
                                .geometryCount(1)
                                .pGeometries(geom);

                VkAccelerationStructureBuildSizesInfoKHR sizes =
                        VkAccelerationStructureBuildSizesInfoKHR.calloc(stack).sType$Default();
                vkGetAccelerationStructureBuildSizesKHR(_ctx.device(),
                        VK_ACCELERATION_STRUCTURE_BUILD_TYPE_DEVICE_KHR,
                        buildInfo, stack.ints(triangleCount), sizes);

                VulkanContext.AllocatedBuffer storage = _ctx.createBuffer(sizes.accelerationStructureSize(),
                        VK_BUFFER_USAGE_ACCELERATION_STRUCTURE_STORAGE_BIT_KHR
                                | VK_BUFFER_USAGE_SHADER_DEVICE_ADDRESS_BIT,
                        VK_MEMORY_PROPERTY_DEVICE_LOCAL_BIT, false, true);

                VkAccelerationStructureCreateInfoKHR createInfo = VkAccelerationStructureCreateInfoKHR.calloc(stack)
                        .sType$Default()
                        .buffer(storage.buffer())
                        .offset(0)
                        .size(sizes.accelerationStructureSize())
                        .type(VK_ACCELERATION_STRUCTURE_TYPE_BOTTOM_LEVEL_KHR);
                LongBuffer pAs = stack.mallocLong(1);
                vkCheck(vkCreateAccelerationStructureKHR(_ctx.device(), createInfo, null, pAs),
                        "vkCreateAccelerationStructureKHR(BLAS)");
                long blasHandle = pAs.get(0);

                long align = _ctx.minScratchOffsetAlignment();
                scratchBuf = _ctx.createBuffer(sizes.buildScratchSize() + align,
                        VK_BUFFER_USAGE_STORAGE_BUFFER_BIT | VK_BUFFER_USAGE_SHADER_DEVICE_ADDRESS_BIT,
                        VK_MEMORY_PROPERTY_DEVICE_LOCAL_BIT, false, true);
                long scratchAddr = alignUp(_ctx.getBufferDeviceAddress(scratchBuf.buffer()), align);

                buildInfo.dstAccelerationStructure(blasHandle);
                buildInfo.scratchData().deviceAddress(scratchAddr);

                VkAccelerationStructureBuildRangeInfoKHR.Buffer range =
                        VkAccelerationStructureBuildRangeInfoKHR.calloc(1, stack)
                                .primitiveCount(triangleCount)
                                .primitiveOffset(0)
                                .firstVertex(0)
                                .transformOffset(0);
                PointerBuffer ppRanges = stack.pointers(range);

                VkCommandBuffer cmd = _ctx.beginSingleTimeCommands();
                vkCmdBuildAccelerationStructuresKHR(cmd,
                        VkAccelerationStructureBuildGeometryInfoKHR.create(buildInfo.address(), 1), ppRanges);
                recordAsBuildBarrier(cmd, stack);
                _ctx.endSingleTimeCommands(cmd);

                VkAccelerationStructureDeviceAddressInfoKHR addrInfo =
                        VkAccelerationStructureDeviceAddressInfoKHR.calloc(stack)
                                .sType$Default()
                                .accelerationStructure(blasHandle);
                long blasAddr = vkGetAccelerationStructureDeviceAddressKHR(_ctx.device(), addrInfo);
                return new Blas(blasHandle, blasAddr, storage, triangleCount);
            }
        } finally {
            _ctx.destroyBuffer(scratchBuf);
            _ctx.destroyBuffer(vertexBuf);
        }
    }

    private Tlas buildTlas(List<Blas> instances, int[] customIndices) {
        int count = instances.size();
        long instBytes = (long) count * VkAccelerationStructureInstanceKHR.SIZEOF;
        VulkanContext.AllocatedBuffer instBuf = _ctx.createBuffer(instBytes,
                VK_BUFFER_USAGE_ACCELERATION_STRUCTURE_BUILD_INPUT_READ_ONLY_BIT_KHR
                        | VK_BUFFER_USAGE_SHADER_DEVICE_ADDRESS_BIT,
                VK_MEMORY_PROPERTY_HOST_VISIBLE_BIT | VK_MEMORY_PROPERTY_HOST_COHERENT_BIT,
                true, true);
        VulkanContext.AllocatedBuffer scratchBuf = null;
        try {
            MemoryUtil.memSet(instBuf.mappedAddress(), 0, instBytes);
            VkAccelerationStructureInstanceKHR.Buffer instView =
                    VkAccelerationStructureInstanceKHR.create(instBuf.mappedAddress(), count);
            for (int i = 0; i < count; i++) {
                VkAccelerationStructureInstanceKHR inst = instView.get(i);
                inst.transform().matrix(0, 1.0f).matrix(5, 1.0f).matrix(10, 1.0f);
                inst.instanceCustomIndex(customIndices[i]);
                inst.mask(0xFF);
                inst.instanceShaderBindingTableRecordOffset(0);
                inst.flags(VK_GEOMETRY_INSTANCE_TRIANGLE_FACING_CULL_DISABLE_BIT_KHR);
                inst.accelerationStructureReference(instances.get(i).deviceAddress);
            }
            long instAddr = _ctx.getBufferDeviceAddress(instBuf.buffer());

            try (MemoryStack stack = stackPush()) {
                VkAccelerationStructureGeometryKHR.Buffer geom = VkAccelerationStructureGeometryKHR.calloc(1, stack)
                        .sType$Default()
                        .geometryType(VK_GEOMETRY_TYPE_INSTANCES_KHR);
                geom.geometry().instances()
                        .sType$Default()
                        .arrayOfPointers(false);
                geom.geometry().instances().data().deviceAddress(instAddr);

                VkAccelerationStructureBuildGeometryInfoKHR buildInfo =
                        VkAccelerationStructureBuildGeometryInfoKHR.calloc(stack)
                                .sType$Default()
                                .type(VK_ACCELERATION_STRUCTURE_TYPE_TOP_LEVEL_KHR)
                                .flags(VK_BUILD_ACCELERATION_STRUCTURE_PREFER_FAST_TRACE_BIT_KHR)
                                .mode(VK_BUILD_ACCELERATION_STRUCTURE_MODE_BUILD_KHR)
                                .geometryCount(1)
                                .pGeometries(geom);

                VkAccelerationStructureBuildSizesInfoKHR sizes =
                        VkAccelerationStructureBuildSizesInfoKHR.calloc(stack).sType$Default();
                vkGetAccelerationStructureBuildSizesKHR(_ctx.device(),
                        VK_ACCELERATION_STRUCTURE_BUILD_TYPE_DEVICE_KHR,
                        buildInfo, stack.ints(count), sizes);

                VulkanContext.AllocatedBuffer storage = _ctx.createBuffer(sizes.accelerationStructureSize(),
                        VK_BUFFER_USAGE_ACCELERATION_STRUCTURE_STORAGE_BIT_KHR
                                | VK_BUFFER_USAGE_SHADER_DEVICE_ADDRESS_BIT,
                        VK_MEMORY_PROPERTY_DEVICE_LOCAL_BIT, false, true);

                VkAccelerationStructureCreateInfoKHR createInfo = VkAccelerationStructureCreateInfoKHR.calloc(stack)
                        .sType$Default()
                        .buffer(storage.buffer())
                        .offset(0)
                        .size(sizes.accelerationStructureSize())
                        .type(VK_ACCELERATION_STRUCTURE_TYPE_TOP_LEVEL_KHR);
                LongBuffer pAs = stack.mallocLong(1);
                vkCheck(vkCreateAccelerationStructureKHR(_ctx.device(), createInfo, null, pAs),
                        "vkCreateAccelerationStructureKHR(TLAS)");
                long tlasHandle = pAs.get(0);

                long align = _ctx.minScratchOffsetAlignment();
                scratchBuf = _ctx.createBuffer(sizes.buildScratchSize() + align,
                        VK_BUFFER_USAGE_STORAGE_BUFFER_BIT | VK_BUFFER_USAGE_SHADER_DEVICE_ADDRESS_BIT,
                        VK_MEMORY_PROPERTY_DEVICE_LOCAL_BIT, false, true);
                long scratchAddr = alignUp(_ctx.getBufferDeviceAddress(scratchBuf.buffer()), align);

                buildInfo.dstAccelerationStructure(tlasHandle);
                buildInfo.scratchData().deviceAddress(scratchAddr);

                VkAccelerationStructureBuildRangeInfoKHR.Buffer range =
                        VkAccelerationStructureBuildRangeInfoKHR.calloc(1, stack)
                                .primitiveCount(count)
                                .primitiveOffset(0)
                                .firstVertex(0)
                                .transformOffset(0);
                PointerBuffer ppRanges = stack.pointers(range);

                VkCommandBuffer cmd = _ctx.beginSingleTimeCommands();
                vkCmdBuildAccelerationStructuresKHR(cmd,
                        VkAccelerationStructureBuildGeometryInfoKHR.create(buildInfo.address(), 1), ppRanges);
                recordAsBuildBarrier(cmd, stack);
                _ctx.endSingleTimeCommands(cmd);

                return new Tlas(tlasHandle, storage);
            }
        } finally {
            _ctx.destroyBuffer(scratchBuf);
            _ctx.destroyBuffer(instBuf);
        }
    }

    private static void recordAsBuildBarrier(VkCommandBuffer cmd, MemoryStack stack) {
        VkMemoryBarrier.Buffer barrier = VkMemoryBarrier.calloc(1, stack)
                .sType$Default()
                .srcAccessMask(VK_ACCESS_ACCELERATION_STRUCTURE_WRITE_BIT_KHR)
                .dstAccessMask(VK_ACCESS_ACCELERATION_STRUCTURE_READ_BIT_KHR);
        vkCmdPipelineBarrier(cmd, VK_PIPELINE_STAGE_ACCELERATION_STRUCTURE_BUILD_BIT_KHR,
                VK_PIPELINE_STAGE_FRAGMENT_SHADER_BIT | VK_PIPELINE_STAGE_ACCELERATION_STRUCTURE_BUILD_BIT_KHR,
                0, barrier, null, null);
    }

    private void appendFaceGeometry(List<Vec3f> vertices, BLVFace face, FloatArrayBuilder posOut,
            TriArrayBuilder triOut) {
        if (face.vertexIds.length < 3 || face.Invisible())
            return;
        boolean isLava = face.attributes.has(FaceAttribute.FACE_IsLava);
        boolean isFluid = face.attributes.has(FaceAttribute.FACE_IsFluid);
        float flag = isLava ? 2.0f : (isFluid ? 1.0f : 0.0f);
        float emit = isLava ? 1.5f : 0.0f;
        Colorf avg = faceAverageColor(face);
        Vec3f n = face.facePlane.normal();

        Vec3f v0 = vertices.get(face.vertexIds[0]);
        for (int z = 0; z < face.vertexIds.length - 2; z++) {
            Vec3f v1 = vertices.get(face.vertexIds[z + 1]);
            Vec3f v2 = vertices.get(face.vertexIds[z + 2]);
            posOut.addVec3(v0);
            posOut.addVec3(v1);
            posOut.addVec3(v2);
            triOut.add(avg, flag, n, emit);
        }
    }

    private Colorf terrainTileColor(OutdoorLocation outdoor, int gx, int gy) {
        TileData tile = outdoor.pTerrain.tileDataByGrid(new Vec2i(gx, gy));
        if (tile == null || tile.textureName == null || tile.textureName.isEmpty())
            return DEFAULT_AVG_COLOR;
        return cachedAverageColor(tile.textureName, tile.flags.has(TileFlag.TILE_GENERATED_TRANSITION));
    }

    private Colorf faceAverageColor(BLVFace face) {
        GraphicsImage tex = face.GetTexture();
        if (tex == null)
            return DEFAULT_AVG_COLOR;
        String name = tex.name();
        Colorf cached = _avgColorCache.get(name);
        if (cached != null)
            return cached;
        Colorf avg = computeAverageColor(tex.rgba());
        _avgColorCache.put(name, avg);
        return avg;
    }

    private Colorf cachedAverageColor(String name, boolean generated) {
        Colorf cached = _avgColorCache.get(name);
        if (cached != null)
            return cached;
        GraphicsImage tex = assets.getBitmap(name, generated);
        Colorf avg = tex != null ? computeAverageColor(tex.rgba()) : DEFAULT_AVG_COLOR;
        _avgColorCache.put(name, avg);
        return avg;
    }

    private static Colorf computeAverageColor(RgbaImage img) {
        if (img == null || img.isEmpty())
            return DEFAULT_AVG_COLOR;
        int[] pixels = img.pixels();
        double rSum = 0.0;
        double gSum = 0.0;
        double bSum = 0.0;
        int count = 0;
        for (int p : pixels) {
            int a = (p >>> 24) & 0xFF;
            if (a == 0)
                continue;
            rSum += (p & 0xFF) / 255.0;
            gSum += ((p >>> 8) & 0xFF) / 255.0;
            bSum += ((p >>> 16) & 0xFF) / 255.0;
            count++;
        }
        if (count == 0)
            return DEFAULT_AVG_COLOR;
        return new Colorf((float) (rSum / count), (float) (gSum / count), (float) (bSum / count));
    }

    private static long computeDoorHash(IndoorLocation indoor) {
        long hash = 1469598103934665603L;
        for (BLVDoor door : indoor.doors) {
            for (int j = 0; j < door.numVertices; j++) {
                int vid = door.pVertexIDs.get(j);
                if (vid < 0 || vid >= indoor.vertices.size())
                    continue;
                Vec3f v = indoor.vertices.get(vid);
                hash = (hash ^ Float.floatToRawIntBits(v.x())) * 1099511628211L;
                hash = (hash ^ Float.floatToRawIntBits(v.y())) * 1099511628211L;
                hash = (hash ^ Float.floatToRawIntBits(v.z())) * 1099511628211L;
            }
        }
        return hash;
    }

    private static void putTri(ByteBuffer buf, int offset, Colorf albedo, float flag,
            float nx, float ny, float nz, float emit) {
        buf.putFloat(offset, albedo.r());
        buf.putFloat(offset + 4, albedo.g());
        buf.putFloat(offset + 8, albedo.b());
        buf.putFloat(offset + 12, flag);
        buf.putFloat(offset + 16, nx);
        buf.putFloat(offset + 20, ny);
        buf.putFloat(offset + 24, nz);
        buf.putFloat(offset + 28, emit);
    }

    private static int[] toIntArray(List<Integer> list) {
        int[] out = new int[list.size()];
        for (int i = 0; i < out.length; i++)
            out[i] = list.get(i);
        return out;
    }

    private static long alignUp(long value, long alignment) {
        return (value + alignment - 1) & ~(alignment - 1);
    }

    private static final class FloatArrayBuilder {
        private float[] _data;
        private int _size = 0;

        FloatArrayBuilder(int initialCapacity) {
            _data = new float[Math.max(16, initialCapacity)];
        }

        void addVec3(Vec3f v) {
            ensure(3);
            _data[_size++] = v.x();
            _data[_size++] = v.y();
            _data[_size++] = v.z();
        }

        float[] toArray() {
            return _data;
        }

        private void ensure(int extra) {
            if (_size + extra > _data.length)
                _data = java.util.Arrays.copyOf(_data, Math.max(_data.length * 2, _size + extra));
        }
    }

    private static final class TriArrayBuilder {
        private float[] _data;
        int count = 0;

        TriArrayBuilder(int initialTris) {
            _data = new float[Math.max(16, initialTris) * 8];
        }

        void add(Colorf albedo, float flag, Vec3f normal, float emit) {
            int offset = count * 8;
            if (offset + 8 > _data.length)
                _data = java.util.Arrays.copyOf(_data, Math.max(_data.length * 2, offset + 8));
            _data[offset] = albedo.r();
            _data[offset + 1] = albedo.g();
            _data[offset + 2] = albedo.b();
            _data[offset + 3] = flag;
            _data[offset + 4] = normal.x();
            _data[offset + 5] = normal.y();
            _data[offset + 6] = normal.z();
            _data[offset + 7] = emit;
            count++;
        }

        void copyTo(ByteBuffer dst) {
            for (int i = 0; i < count * 8; i++)
                dst.putFloat(_data[i]);
        }
    }
}

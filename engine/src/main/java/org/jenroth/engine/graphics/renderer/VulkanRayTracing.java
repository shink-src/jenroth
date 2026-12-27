package org.jenroth.engine.graphics.renderer;

import static org.lwjgl.system.MemoryStack.stackPush;
import static org.lwjgl.vulkan.KHRAccelerationStructure.*;
import static org.lwjgl.vulkan.VK10.*;
import static org.lwjgl.vulkan.VK12.VK_BUFFER_USAGE_SHADER_DEVICE_ADDRESS_BIT;
import static org.jenroth.engine.AssetsManager.assets;
import static org.jenroth.engine.graphics.renderer.VulkanCheck.vkCheck;
import static org.jenroth.library.logger.Logger.mmInfo;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.nio.LongBuffer;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.EnumMap;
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
import org.jenroth.core.time.Duration;
import org.jenroth.engine.Engine;
import org.jenroth.engine.Party;
import org.jenroth.engine.data.DecorationData;
import org.jenroth.engine.data.DecorationDataFlag;
import org.jenroth.engine.data.DecorationId;
import org.jenroth.engine.data.TileData;
import org.jenroth.engine.data.TileFlag;
import org.jenroth.engine.graphics.BLVDoor;
import org.jenroth.engine.graphics.BLVFace;
import org.jenroth.engine.graphics.BSPModel;
import org.jenroth.engine.graphics.FaceAttribute;
import org.jenroth.engine.graphics.GraphicsImage;
import org.jenroth.engine.graphics.IndoorLocation;
import org.jenroth.engine.graphics.OutdoorLocation;
import org.jenroth.engine.graphics.SpriteFrame;
import org.jenroth.engine.graphics.SpriteFrameTable;
import org.jenroth.engine.objects.AIState;
import org.jenroth.engine.objects.Actor;
import org.jenroth.engine.objects.ActorBuff;
import org.jenroth.engine.objects.LevelDecoration;
import org.jenroth.engine.objects.LevelDecorationFlag;
import org.jenroth.engine.spells.SpellBuff;
import org.jenroth.engine.tables.DecorationTable;
import org.jenroth.library.color.Color;
import org.jenroth.library.color.Colorf;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.library.geometry.Vec3f;
import org.jenroth.library.image.RgbaImage;
import org.jenroth.utility.Flags;

/**
 * Manages hardware-accelerated Vulkan acceleration structures (BLAS/TLAS) and per-triangle
 * material/normal SSBO data for {@code VK_KHR_ray_query} inline ray tracing.
 */
final class VulkanRayTracing implements AutoCloseable {
    static final int INSTANCE_MASK_WORLD = 0x01;
    static final int INSTANCE_MASK_ACTOR = 0x02;
    static final int INSTANCE_MASK_DECORATION = 0x04;

    record SceneHandle(long tlasHandle, long triBuffer, long triBufferSize) {}
    record ActorShadowProxy(float x, float y, float z, float radius, float height) {}
    record ProxyMesh(float[] positions, float[] normals, int triangleCount) {}
    record DecorationProfile(float[] zLevels, float[] radii, Colorf avgColor) {
        float height() {
            return zLevels[zLevels.length - 1] - zLevels[0];
        }

        float maxRadius() {
            float max = 0.0f;
            for (float r : radii) {
                if (r > max)
                    max = r;
            }
            return max;
        }
    }

    private record Blas(long handle, long deviceAddress, VulkanContext.AllocatedBuffer storage, int triangleCount) {}
    private record Tlas(long handle, VulkanContext.AllocatedBuffer storage) {}
    private record TlasInstance(long blasDeviceAddress, int customIndex, int mask,
            float sx, float sy, float sz, float tx, float ty, float tz) {
        static TlasInstance world(Blas blas, int customIndex) {
            return new TlasInstance(blas.deviceAddress, customIndex, INSTANCE_MASK_WORLD,
                    1.0f, 1.0f, 1.0f, 0.0f, 0.0f, 0.0f);
        }

        static TlasInstance decoration(Blas blas, int customIndex) {
            return new TlasInstance(blas.deviceAddress, customIndex, INSTANCE_MASK_DECORATION,
                    1.0f, 1.0f, 1.0f, 0.0f, 0.0f, 0.0f);
        }

        static TlasInstance actor(Blas proxyBlas, int customIndex, ActorShadowProxy p) {
            return new TlasInstance(proxyBlas.deviceAddress, customIndex, INSTANCE_MASK_ACTOR,
                    p.radius, p.radius, p.height, p.x, p.y, p.z);
        }
    }
    private static final class DynamicTlasSlot {
        final long tlasHandle;
        final VulkanContext.AllocatedBuffer tlasStorage;
        final VulkanContext.AllocatedBuffer instanceBuffer;
        final VulkanContext.AllocatedBuffer scratchBuffer;
        final int maxInstances;
        long builtStaticGen = Long.MIN_VALUE;
        long builtActorHash = Long.MIN_VALUE;

        DynamicTlasSlot(long tlasHandle, VulkanContext.AllocatedBuffer tlasStorage,
                VulkanContext.AllocatedBuffer instanceBuffer, VulkanContext.AllocatedBuffer scratchBuffer,
                int maxInstances) {
            this.tlasHandle = tlasHandle;
            this.tlasStorage = tlasStorage;
            this.instanceBuffer = instanceBuffer;
            this.scratchBuffer = scratchBuffer;
            this.maxInstances = maxInstances;
        }
    }
    private record RetiredResources(long frameNumber, List<Blas> blases, List<Tlas> tlases,
            List<VulkanContext.AllocatedBuffer> buffers) {}

    private static final int RT_TRI_BYTES = 32; // vec4 albedoFlags + vec4 normalEmit
    private static final int DECORATION_SEGMENTS = 8;
    private static final int DECORATION_RING_COUNT = 7;
    private static final Colorf DEFAULT_AVG_COLOR = new Colorf(0.55f, 0.55f, 0.55f);
    private static final Colorf DEFAULT_FOLIAGE_COLOR = new Colorf(0.18f, 0.30f, 0.14f);
    private static final Colorf ACTOR_PROXY_ALBEDO = new Colorf(0.28f, 0.25f, 0.22f);

    private final VulkanContext ctx;
    private final Deque<RetiredResources> retired = new ArrayDeque<>();
    private final Map<String, Colorf> avgColorCache = new HashMap<>();

    // Fallback 1-degenerate-triangle scene so descriptor writes always receive valid handles.
    private final Blas dummyBlas;
    private final Tlas dummyTlas;
    private final VulkanContext.AllocatedBuffer dummyTriBuffer;
    private final SceneHandle dummyScene;

    // Reusable unit humanoid/creature silhouette proxy for actor shadow casting.
    private final Blas actorProxyBlas;
    private final ByteBuffer actorProxyTriBytes;
    private final int actorProxyTriCount;

    // Outdoor scene state (terrain + buildings + static decorations + dynamic actor proxies).
    private boolean outdoorBuilt = false;
    private Blas outdoorTerrainBlas;
    private Blas outdoorBuildingBlas;
    private Blas outdoorDecorationBlas;
    private int outdoorBuildingTriOffset = 0;
    private int outdoorDecorationTriOffset = 0;
    private int outdoorActorTriOffset = 0;
    private long outdoorStaticGen = 0;
    private final DynamicTlasSlot[] outdoorTlasSlots = new DynamicTlasSlot[VulkanSwapchain.MAX_FRAMES_IN_FLIGHT];
    private VulkanContext.AllocatedBuffer outdoorTriBuffer;
    private SceneHandle outdoorScene;

    // Indoor scene state (static faces + dynamic doors + dynamic actor proxies).
    private boolean indoorStaticBuilt = false;
    private Blas indoorStaticBlas;
    private ByteBuffer indoorStaticTriBytes;
    private int indoorStaticTriCount = 0;
    private Set<Integer> indoorDoorFaceIds = new HashSet<>();
    private Blas indoorDoorBlas;
    private int indoorActorTriOffset = 0;
    private long indoorStaticGen = 0;
    private final DynamicTlasSlot[] indoorTlasSlots = new DynamicTlasSlot[VulkanSwapchain.MAX_FRAMES_IN_FLIGHT];
    private VulkanContext.AllocatedBuffer indoorTriBuffer;
    private SceneHandle indoorScene;
    private long lastDoorHash = Long.MIN_VALUE;

    VulkanRayTracing(VulkanContext ctx) {
        this.ctx = ctx;
        float[] dummyPos = {0.0f, 0.0f, -100000.0f, 0.001f, 0.0f, -100000.0f, 0.0f, 0.001f, -100000.0f};
        dummyBlas = buildBlas(dummyPos, 1);
        dummyTlas = buildTlas(List.of(TlasInstance.world(dummyBlas, 0)));
        ByteBuffer dummyTri = ByteBuffer.allocate(RT_TRI_BYTES).order(ByteOrder.LITTLE_ENDIAN);
        putTri(dummyTri, 0, DEFAULT_AVG_COLOR, 0.0f, 0.0f, 0.0f, 1.0f, 0.0f);
        dummyTri.flip();
        dummyTriBuffer = this.ctx.createDeviceLocalBuffer(dummyTri, VK_BUFFER_USAGE_STORAGE_BUFFER_BIT);
        dummyScene = new SceneHandle(dummyTlas.handle, dummyTriBuffer.buffer(), dummyTriBuffer.size());

        ProxyMesh proxyMesh = buildActorProxyMesh();
        actorProxyTriCount = proxyMesh.triangleCount();
        actorProxyBlas = buildBlas(proxyMesh.positions(), actorProxyTriCount);
        actorProxyTriBytes = ByteBuffer.allocate(actorProxyTriCount * RT_TRI_BYTES).order(ByteOrder.LITTLE_ENDIAN);
        for (int i = 0; i < actorProxyTriCount; i++) {
            int nBase = i * 3;
            putTri(actorProxyTriBytes, i * RT_TRI_BYTES, ACTOR_PROXY_ALBEDO, 0.0f,
                    proxyMesh.normals()[nBase], proxyMesh.normals()[nBase + 1], proxyMesh.normals()[nBase + 2], 0.0f);
        }
        actorProxyTriBytes.position(actorProxyTriCount * RT_TRI_BYTES);
        actorProxyTriBytes.flip();
    }

    SceneHandle outdoorScene() {
        return outdoorScene != null ? outdoorScene : dummyScene;
    }

    SceneHandle indoorScene() {
        return indoorScene != null ? indoorScene : dummyScene;
    }

    void ensureOutdoorScene(VkCommandBuffer cmd, int frameIndex, long currentFrame, Runnable beforeCmdBuild,
            OpenGLShaderParams.ShaderVertex[] terrainVerts, OutdoorLocation outdoor, List<Actor> actors,
            List<LevelDecoration> decorations) {
        if (outdoor == null)
            return;

        if (!outdoorBuilt) {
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

            FloatArrayBuilder decorPos = new FloatArrayBuilder(4096);
            TriArrayBuilder decorTris = new TriArrayBuilder(1024);
            appendDecorationGeometry(decorations, decorPos, decorTris);

            if (terrainTris.count > 0)
                outdoorTerrainBlas = buildBlas(terrainPos.toArray(), terrainTris.count);
            outdoorBuildingTriOffset = terrainTris.count;
            if (bldgTris.count > 0)
                outdoorBuildingBlas = buildBlas(bldgPos.toArray(), bldgTris.count);
            outdoorDecorationTriOffset = terrainTris.count + bldgTris.count;
            if (decorTris.count > 0)
                outdoorDecorationBlas = buildBlas(decorPos.toArray(), decorTris.count);
            outdoorActorTriOffset = outdoorDecorationTriOffset + decorTris.count;

            ByteBuffer combinedTris = ByteBuffer
                    .allocate((outdoorActorTriOffset + actorProxyTriCount) * RT_TRI_BYTES)
                    .order(ByteOrder.LITTLE_ENDIAN);
            terrainTris.copyTo(combinedTris);
            bldgTris.copyTo(combinedTris);
            decorTris.copyTo(combinedTris);
            combinedTris.put(actorProxyTriBytes.duplicate());
            combinedTris.flip();
            outdoorTriBuffer = ctx.createDeviceLocalBuffer(combinedTris, VK_BUFFER_USAGE_STORAGE_BUFFER_BIT);
            outdoorStaticGen++;
            outdoorBuilt = true;
            mmInfo("Built outdoor RT acceleration structure (terrainTris={}, buildingTris={}, decorTris={}, actorProxyTris={}).",
                    terrainTris.count, bldgTris.count, decorTris.count, actorProxyTriCount);
        }

        List<ActorShadowProxy> proxies = collectActorShadowProxies(actors);
        long actorHash = computeActorHash(proxies);
        List<TlasInstance> instances = new ArrayList<>(3 + proxies.size());
        if (outdoorTerrainBlas != null)
            instances.add(TlasInstance.world(outdoorTerrainBlas, 0));
        if (outdoorBuildingBlas != null)
            instances.add(TlasInstance.world(outdoorBuildingBlas, outdoorBuildingTriOffset));
        if (outdoorDecorationBlas != null)
            instances.add(TlasInstance.decoration(outdoorDecorationBlas, outdoorDecorationTriOffset));
        for (ActorShadowProxy proxy : proxies)
            instances.add(TlasInstance.actor(actorProxyBlas, outdoorActorTriOffset, proxy));

        if (instances.isEmpty()) {
            outdoorScene = dummyScene;
        } else {
            long tlasHandle = updateDynamicTlasSlot(outdoorTlasSlots, frameIndex, currentFrame, cmd, beforeCmdBuild,
                    outdoorStaticGen, actorHash, instances);
            outdoorScene = new SceneHandle(tlasHandle, outdoorTriBuffer.buffer(), outdoorTriBuffer.size());
        }
    }

    void ensureIndoorScene(VkCommandBuffer cmd, int frameIndex, long currentFrame, Runnable beforeCmdBuild,
            IndoorLocation indoor, List<Actor> actors) {
        if (indoor == null)
            return;

        if (!indoorStaticBuilt) {
            indoorDoorFaceIds = new HashSet<>();
            for (BLVDoor door : indoor.doors) {
                for (int j = 0; j < door.numFaces; j++)
                    indoorDoorFaceIds.add((int) door.pFaceIDs.get(j));
            }

            FloatArrayBuilder staticPos = new FloatArrayBuilder(8192);
            TriArrayBuilder staticTris = new TriArrayBuilder(2048);
            for (int faceId = 0; faceId < indoor.faces.size(); faceId++) {
                if (indoorDoorFaceIds.contains(faceId))
                    continue;
                BLVFace face = indoor.faces.get(faceId);
                if (face.isPortal() || face.indoorSky())
                    continue;
                appendFaceGeometry(indoor.vertices, face, staticPos, staticTris);
            }

            if (staticTris.count > 0) {
                indoorStaticBlas = buildBlas(staticPos.toArray(), staticTris.count);
                indoorStaticTriCount = staticTris.count;
                indoorStaticTriBytes = ByteBuffer.allocate(staticTris.count * RT_TRI_BYTES)
                        .order(ByteOrder.LITTLE_ENDIAN);
                staticTris.copyTo(indoorStaticTriBytes);
                indoorStaticTriBytes.flip();
            } else {
                indoorStaticBlas = null;
                indoorStaticTriCount = 0;
                indoorStaticTriBytes = ByteBuffer.allocate(0).order(ByteOrder.LITTLE_ENDIAN);
            }
            indoorStaticBuilt = true;
            lastDoorHash = Long.MIN_VALUE;
        }

        long doorHash = computeDoorHash(indoor);
        if (indoorTriBuffer == null || doorHash != lastDoorHash) {
            List<Blas> oldBlas = new ArrayList<>(1);
            List<VulkanContext.AllocatedBuffer> oldBufs = new ArrayList<>(1);
            if (indoorDoorBlas != null) {
                oldBlas.add(indoorDoorBlas);
                indoorDoorBlas = null;
            }
            if (indoorTriBuffer != null) {
                oldBufs.add(indoorTriBuffer);
                indoorTriBuffer = null;
            }
            if (!oldBlas.isEmpty() || !oldBufs.isEmpty())
                retired.addLast(new RetiredResources(currentFrame, oldBlas, List.of(), oldBufs));

            FloatArrayBuilder doorPos = new FloatArrayBuilder(512);
            TriArrayBuilder doorTris = new TriArrayBuilder(128);
            for (int faceId : indoorDoorFaceIds) {
                if (faceId < 0 || faceId >= indoor.faces.size())
                    continue;
                BLVFace face = indoor.faces.get(faceId);
                if (face.isPortal() || face.indoorSky())
                    continue;
                appendFaceGeometry(indoor.vertices, face, doorPos, doorTris);
            }

            if (doorTris.count > 0)
                indoorDoorBlas = buildBlas(doorPos.toArray(), doorTris.count);
            indoorActorTriOffset = indoorStaticTriCount + doorTris.count;

            ByteBuffer combined = ByteBuffer
                    .allocate((indoorActorTriOffset + actorProxyTriCount) * RT_TRI_BYTES)
                    .order(ByteOrder.LITTLE_ENDIAN);
            combined.put(indoorStaticTriBytes.duplicate());
            doorTris.copyTo(combined);
            combined.put(actorProxyTriBytes.duplicate());
            combined.flip();
            indoorTriBuffer = ctx.createDeviceLocalBuffer(combined, VK_BUFFER_USAGE_STORAGE_BUFFER_BIT);
            indoorStaticGen++;
            lastDoorHash = doorHash;
        }

        List<ActorShadowProxy> proxies = collectActorShadowProxies(actors);
        long actorHash = computeActorHash(proxies);
        List<TlasInstance> instances = new ArrayList<>(2 + proxies.size());
        if (indoorStaticBlas != null)
            instances.add(TlasInstance.world(indoorStaticBlas, 0));
        if (indoorDoorBlas != null)
            instances.add(TlasInstance.world(indoorDoorBlas, indoorStaticTriCount));
        for (ActorShadowProxy proxy : proxies)
            instances.add(TlasInstance.actor(actorProxyBlas, indoorActorTriOffset, proxy));

        if (instances.isEmpty()) {
            indoorScene = dummyScene;
        } else {
            long tlasHandle = updateDynamicTlasSlot(indoorTlasSlots, frameIndex, currentFrame, cmd, beforeCmdBuild,
                    indoorStaticGen, actorHash, instances);
            indoorScene = new SceneHandle(tlasHandle, indoorTriBuffer.buffer(), indoorTriBuffer.size());
        }
    }

    /** Builds a standalone BLAS + TLAS + SSBO scene for unit/hardware tests. */
    SceneHandle buildTestScene(float[] positions, float[] normals, float[] albedos) {
        int triCount = positions.length / 9;
        Blas blas = buildBlas(positions, triCount);
        Tlas tlas = buildTlas(List.of(TlasInstance.world(blas, 0)));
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
        VulkanContext.AllocatedBuffer triBuf = ctx.createDeviceLocalBuffer(tris, VK_BUFFER_USAGE_STORAGE_BUFFER_BIT);
        retired.addLast(new RetiredResources(-1L, List.of(blas), List.of(tlas), List.of(triBuf)));
        return new SceneHandle(tlas.handle, triBuf.buffer(), triBuf.size());
    }

    /** Builds a standalone world + instanced actor proxy BLAS/TLAS/SSBO scene for live GPU tests. */
    SceneHandle buildTestSceneWithActors(float[] positions, float[] normals, float[] albedos, List<Actor> actors) {
        int triCount = positions.length / 9;
        Blas worldBlas = buildBlas(positions, triCount);
        List<ActorShadowProxy> proxies = collectActorShadowProxies(actors);
        List<TlasInstance> instances = new ArrayList<>(1 + proxies.size());
        instances.add(TlasInstance.world(worldBlas, 0));
        for (ActorShadowProxy proxy : proxies)
            instances.add(TlasInstance.actor(actorProxyBlas, triCount, proxy));
        Tlas tlas = buildTlas(instances);
        ByteBuffer tris = ByteBuffer.allocate((triCount + actorProxyTriCount) * RT_TRI_BYTES)
                .order(ByteOrder.LITTLE_ENDIAN);
        for (int i = 0; i < triCount; i++) {
            int nBase = i * 3;
            int aBase = i * 3;
            putTri(tris, i * RT_TRI_BYTES,
                    new Colorf(albedos[aBase], albedos[aBase + 1], albedos[aBase + 2]),
                    0.0f, normals[nBase], normals[nBase + 1], normals[nBase + 2], 0.0f);
        }
        tris.position(triCount * RT_TRI_BYTES);
        tris.put(actorProxyTriBytes.duplicate());
        tris.flip();
        VulkanContext.AllocatedBuffer triBuf = ctx.createDeviceLocalBuffer(tris, VK_BUFFER_USAGE_STORAGE_BUFFER_BIT);
        retired.addLast(new RetiredResources(-1L, List.of(worldBlas), List.of(tlas), List.of(triBuf)));
        return new SceneHandle(tlas.handle, triBuf.buffer(), triBuf.size());
    }

    /** Builds a standalone world + static tree/decoration BLAS/TLAS/SSBO scene for live GPU tests. */
    SceneHandle buildTestSceneWithDecorations(float[] positions, float[] normals, float[] albedos,
            List<Vec3f> treePositions, DecorationProfile profile) {
        int triCount = positions.length / 9;
        Blas worldBlas = buildBlas(positions, triCount);
        FloatArrayBuilder decorPos = new FloatArrayBuilder(treePositions.size() * 128 * 9);
        TriArrayBuilder decorTris = new TriArrayBuilder(treePositions.size() * 128);
        for (Vec3f pos : treePositions)
            appendRevolvedProfile(profile, pos.x(), pos.y(), pos.z(), DECORATION_SEGMENTS, decorPos, decorTris);
        Blas decorBlas = buildBlas(decorPos.toArray(), decorTris.count);
        Tlas tlas = buildTlas(List.of(
                TlasInstance.world(worldBlas, 0),
                TlasInstance.decoration(decorBlas, triCount)));
        ByteBuffer tris = ByteBuffer.allocate((triCount + decorTris.count) * RT_TRI_BYTES)
                .order(ByteOrder.LITTLE_ENDIAN);
        for (int i = 0; i < triCount; i++) {
            int nBase = i * 3;
            int aBase = i * 3;
            putTri(tris, i * RT_TRI_BYTES,
                    new Colorf(albedos[aBase], albedos[aBase + 1], albedos[aBase + 2]),
                    0.0f, normals[nBase], normals[nBase + 1], normals[nBase + 2], 0.0f);
        }
        tris.position(triCount * RT_TRI_BYTES);
        decorTris.copyTo(tris);
        tris.flip();
        VulkanContext.AllocatedBuffer triBuf = ctx.createDeviceLocalBuffer(tris, VK_BUFFER_USAGE_STORAGE_BUFFER_BIT);
        retired.addLast(new RetiredResources(-1L, List.of(worldBlas, decorBlas), List.of(tlas), List.of(triBuf)));
        return new SceneHandle(tlas.handle, triBuf.buffer(), triBuf.size());
    }

    void releaseOutdoor(long currentFrame) {
        List<Blas> blases = new ArrayList<>(3);
        List<Tlas> tlases = new ArrayList<>(outdoorTlasSlots.length);
        List<VulkanContext.AllocatedBuffer> bufs = new ArrayList<>(1 + outdoorTlasSlots.length * 2);
        if (outdoorTerrainBlas != null) {
            blases.add(outdoorTerrainBlas);
            outdoorTerrainBlas = null;
        }
        if (outdoorBuildingBlas != null) {
            blases.add(outdoorBuildingBlas);
            outdoorBuildingBlas = null;
        }
        if (outdoorDecorationBlas != null) {
            blases.add(outdoorDecorationBlas);
            outdoorDecorationBlas = null;
        }
        retireDynamicTlasSlots(outdoorTlasSlots, tlases, bufs);
        if (outdoorTriBuffer != null) {
            bufs.add(outdoorTriBuffer);
            outdoorTriBuffer = null;
        }
        if (!blases.isEmpty() || !tlases.isEmpty() || !bufs.isEmpty())
            retired.addLast(new RetiredResources(currentFrame, blases, tlases, bufs));
        outdoorScene = null;
        outdoorBuilt = false;
        outdoorBuildingTriOffset = 0;
        outdoorDecorationTriOffset = 0;
        outdoorActorTriOffset = 0;
    }

    void releaseIndoor(long currentFrame) {
        List<Blas> blases = new ArrayList<>(2);
        List<Tlas> tlases = new ArrayList<>(indoorTlasSlots.length);
        List<VulkanContext.AllocatedBuffer> bufs = new ArrayList<>(1 + indoorTlasSlots.length * 2);
        if (indoorStaticBlas != null) {
            blases.add(indoorStaticBlas);
            indoorStaticBlas = null;
        }
        if (indoorDoorBlas != null) {
            blases.add(indoorDoorBlas);
            indoorDoorBlas = null;
        }
        retireDynamicTlasSlots(indoorTlasSlots, tlases, bufs);
        if (indoorTriBuffer != null) {
            bufs.add(indoorTriBuffer);
            indoorTriBuffer = null;
        }
        if (!blases.isEmpty() || !tlases.isEmpty() || !bufs.isEmpty())
            retired.addLast(new RetiredResources(currentFrame, blases, tlases, bufs));
        indoorScene = null;
        indoorStaticBuilt = false;
        indoorStaticTriBytes = null;
        indoorStaticTriCount = 0;
        indoorActorTriOffset = 0;
        indoorDoorFaceIds.clear();
        lastDoorHash = Long.MIN_VALUE;
    }

    private static void retireDynamicTlasSlots(DynamicTlasSlot[] slots, List<Tlas> tlases,
            List<VulkanContext.AllocatedBuffer> bufs) {
        for (int i = 0; i < slots.length; i++) {
            DynamicTlasSlot slot = slots[i];
            if (slot != null) {
                tlases.add(new Tlas(slot.tlasHandle, slot.tlasStorage));
                if (slot.instanceBuffer != null)
                    bufs.add(slot.instanceBuffer);
                if (slot.scratchBuffer != null)
                    bufs.add(slot.scratchBuffer);
                slots[i] = null;
            }
        }
    }

    void flushDeferredDeletes(long currentFrame, boolean all) {
        while (!retired.isEmpty()) {
            RetiredResources head = retired.peekFirst();
            if (!all && (head.frameNumber < 0
                    || currentFrame - head.frameNumber < VulkanSwapchain.MAX_FRAMES_IN_FLIGHT)) {
                break;
            }
            retired.removeFirst();
            destroyRetired(head);
        }
    }

    @Override
    public void close() {
        releaseOutdoor(Long.MAX_VALUE);
        releaseIndoor(Long.MAX_VALUE);
        flushDeferredDeletes(Long.MAX_VALUE, true);
        destroyBlas(actorProxyBlas);
        destroyTlas(dummyTlas);
        destroyBlas(dummyBlas);
        ctx.destroyBuffer(dummyTriBuffer);
    }

    private void destroyRetired(RetiredResources res) {
        for (Tlas t : res.tlases)
            destroyTlas(t);
        for (Blas b : res.blases)
            destroyBlas(b);
        for (VulkanContext.AllocatedBuffer buf : res.buffers)
            ctx.destroyBuffer(buf);
    }

    private void destroyBlas(Blas blas) {
        if (blas == null)
            return;
        vkDestroyAccelerationStructureKHR(ctx.device(), blas.handle, null);
        ctx.destroyBuffer(blas.storage);
    }

    private void destroyTlas(Tlas tlas) {
        if (tlas == null)
            return;
        vkDestroyAccelerationStructureKHR(ctx.device(), tlas.handle, null);
        ctx.destroyBuffer(tlas.storage);
    }

    private Blas buildBlas(float[] positions, int triangleCount) {
        int vertexCount = triangleCount * 3;
        long vertexBytes = (long) vertexCount * 3 * Float.BYTES;
        VulkanContext.AllocatedBuffer vertexBuf = ctx.createBuffer(vertexBytes,
                VK_BUFFER_USAGE_ACCELERATION_STRUCTURE_BUILD_INPUT_READ_ONLY_BIT_KHR
                        | VK_BUFFER_USAGE_SHADER_DEVICE_ADDRESS_BIT,
                VK_MEMORY_PROPERTY_HOST_VISIBLE_BIT | VK_MEMORY_PROPERTY_HOST_COHERENT_BIT,
                true, true);
        VulkanContext.AllocatedBuffer scratchBuf = null;
        try {
            FloatBuffer fb = MemoryUtil.memByteBuffer(vertexBuf.mappedAddress(), (int) vertexBytes)
                    .order(ByteOrder.nativeOrder()).asFloatBuffer();
            fb.put(positions, 0, vertexCount * 3);
            long vertexAddr = ctx.getBufferDeviceAddress(vertexBuf.buffer());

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
                vkGetAccelerationStructureBuildSizesKHR(ctx.device(),
                        VK_ACCELERATION_STRUCTURE_BUILD_TYPE_DEVICE_KHR,
                        buildInfo, stack.ints(triangleCount), sizes);

                VulkanContext.AllocatedBuffer storage = ctx.createBuffer(sizes.accelerationStructureSize(),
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
                vkCheck(vkCreateAccelerationStructureKHR(ctx.device(), createInfo, null, pAs),
                        "vkCreateAccelerationStructureKHR(BLAS)");
                long blasHandle = pAs.get(0);

                long align = ctx.minScratchOffsetAlignment();
                scratchBuf = ctx.createBuffer(sizes.buildScratchSize() + align,
                        VK_BUFFER_USAGE_STORAGE_BUFFER_BIT | VK_BUFFER_USAGE_SHADER_DEVICE_ADDRESS_BIT,
                        VK_MEMORY_PROPERTY_DEVICE_LOCAL_BIT, false, true);
                long scratchAddr = alignUp(ctx.getBufferDeviceAddress(scratchBuf.buffer()), align);

                buildInfo.dstAccelerationStructure(blasHandle);
                buildInfo.scratchData().deviceAddress(scratchAddr);

                VkAccelerationStructureBuildRangeInfoKHR.Buffer range =
                        VkAccelerationStructureBuildRangeInfoKHR.calloc(1, stack)
                                .primitiveCount(triangleCount)
                                .primitiveOffset(0)
                                .firstVertex(0)
                                .transformOffset(0);
                PointerBuffer ppRanges = stack.pointers(range);

                VkCommandBuffer cmd = ctx.beginSingleTimeCommands();
                vkCmdBuildAccelerationStructuresKHR(cmd,
                        VkAccelerationStructureBuildGeometryInfoKHR.create(buildInfo.address(), 1), ppRanges);
                recordAsBuildBarrier(cmd, stack);
                ctx.endSingleTimeCommands(cmd);

                VkAccelerationStructureDeviceAddressInfoKHR addrInfo =
                        VkAccelerationStructureDeviceAddressInfoKHR.calloc(stack)
                                .sType$Default()
                                .accelerationStructure(blasHandle);
                long blasAddr = vkGetAccelerationStructureDeviceAddressKHR(ctx.device(), addrInfo);
                return new Blas(blasHandle, blasAddr, storage, triangleCount);
            }
        } finally {
            ctx.destroyBuffer(scratchBuf);
            ctx.destroyBuffer(vertexBuf);
        }
    }

    private long updateDynamicTlasSlot(DynamicTlasSlot[] slots, int frameIndex, long currentFrame,
            VkCommandBuffer cmd, Runnable beforeCmdBuild, long staticGen, long actorHash,
            List<TlasInstance> instances) {
        if (instances.isEmpty())
            return 0L;

        DynamicTlasSlot slot = slots[frameIndex];
        if (slot != null && slot.builtStaticGen == staticGen && slot.builtActorHash == actorHash)
            return slot.tlasHandle;

        if (beforeCmdBuild != null)
            beforeCmdBuild.run();

        int count = instances.size();
        if (slot == null || slot.maxInstances < count) {
            if (slot != null) {
                List<VulkanContext.AllocatedBuffer> oldBufs = new ArrayList<>(2);
                if (slot.instanceBuffer != null)
                    oldBufs.add(slot.instanceBuffer);
                if (slot.scratchBuffer != null)
                    oldBufs.add(slot.scratchBuffer);
                retired.addLast(new RetiredResources(currentFrame, List.of(),
                        List.of(new Tlas(slot.tlasHandle, slot.tlasStorage)), oldBufs));
            }
            int capacity = Math.max(64, Integer.highestOneBit(Math.max(1, count - 1)) << 1);
            long instBytes = (long) capacity * VkAccelerationStructureInstanceKHR.SIZEOF;
            VulkanContext.AllocatedBuffer instBuf = ctx.createBuffer(instBytes,
                    VK_BUFFER_USAGE_ACCELERATION_STRUCTURE_BUILD_INPUT_READ_ONLY_BIT_KHR
                            | VK_BUFFER_USAGE_SHADER_DEVICE_ADDRESS_BIT,
                    VK_MEMORY_PROPERTY_HOST_VISIBLE_BIT | VK_MEMORY_PROPERTY_HOST_COHERENT_BIT,
                    true, true);
            long instAddr = ctx.getBufferDeviceAddress(instBuf.buffer());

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
                                .flags(VK_BUILD_ACCELERATION_STRUCTURE_PREFER_FAST_BUILD_BIT_KHR)
                                .mode(VK_BUILD_ACCELERATION_STRUCTURE_MODE_BUILD_KHR)
                                .geometryCount(1)
                                .pGeometries(geom);

                VkAccelerationStructureBuildSizesInfoKHR sizes =
                        VkAccelerationStructureBuildSizesInfoKHR.calloc(stack).sType$Default();
                vkGetAccelerationStructureBuildSizesKHR(ctx.device(),
                        VK_ACCELERATION_STRUCTURE_BUILD_TYPE_DEVICE_KHR,
                        buildInfo, stack.ints(capacity), sizes);

                VulkanContext.AllocatedBuffer storage = ctx.createBuffer(sizes.accelerationStructureSize(),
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
                vkCheck(vkCreateAccelerationStructureKHR(ctx.device(), createInfo, null, pAs),
                        "vkCreateAccelerationStructureKHR(DynamicTLAS)");
                long tlasHandle = pAs.get(0);

                long align = ctx.minScratchOffsetAlignment();
                VulkanContext.AllocatedBuffer scratchBuf = ctx.createBuffer(sizes.buildScratchSize() + align,
                        VK_BUFFER_USAGE_STORAGE_BUFFER_BIT | VK_BUFFER_USAGE_SHADER_DEVICE_ADDRESS_BIT,
                        VK_MEMORY_PROPERTY_DEVICE_LOCAL_BIT, false, true);

                slot = new DynamicTlasSlot(tlasHandle, storage, instBuf, scratchBuf, capacity);
                slots[frameIndex] = slot;
            }
        }

        writeTlasInstances(slot.instanceBuffer.mappedAddress(), instances);
        long instAddr = ctx.getBufferDeviceAddress(slot.instanceBuffer.buffer());
        long scratchAddr = alignUp(ctx.getBufferDeviceAddress(slot.scratchBuffer.buffer()),
                ctx.minScratchOffsetAlignment());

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
                            .flags(VK_BUILD_ACCELERATION_STRUCTURE_PREFER_FAST_BUILD_BIT_KHR)
                            .mode(VK_BUILD_ACCELERATION_STRUCTURE_MODE_BUILD_KHR)
                            .dstAccelerationStructure(slot.tlasHandle)
                            .geometryCount(1)
                            .pGeometries(geom);
            buildInfo.scratchData().deviceAddress(scratchAddr);

            VkAccelerationStructureBuildRangeInfoKHR.Buffer range =
                    VkAccelerationStructureBuildRangeInfoKHR.calloc(1, stack)
                            .primitiveCount(count)
                            .primitiveOffset(0)
                            .firstVertex(0)
                            .transformOffset(0);
            PointerBuffer ppRanges = stack.pointers(range);

            vkCmdBuildAccelerationStructuresKHR(cmd,
                    VkAccelerationStructureBuildGeometryInfoKHR.create(buildInfo.address(), 1), ppRanges);
            recordAsBuildBarrier(cmd, stack);
        }

        slot.builtStaticGen = staticGen;
        slot.builtActorHash = actorHash;
        return slot.tlasHandle;
    }

    private static void writeTlasInstances(long mappedAddress, List<TlasInstance> instances) {
        int count = instances.size();
        long bytes = (long) count * VkAccelerationStructureInstanceKHR.SIZEOF;
        MemoryUtil.memSet(mappedAddress, 0, bytes);
        VkAccelerationStructureInstanceKHR.Buffer instView =
                VkAccelerationStructureInstanceKHR.create(mappedAddress, count);
        for (int i = 0; i < count; i++) {
            TlasInstance it = instances.get(i);
            VkAccelerationStructureInstanceKHR inst = instView.get(i);
            inst.transform()
                    .matrix(0, it.sx).matrix(3, it.tx)
                    .matrix(5, it.sy).matrix(7, it.ty)
                    .matrix(10, it.sz).matrix(11, it.tz);
            inst.instanceCustomIndex(it.customIndex);
            inst.mask(it.mask);
            inst.instanceShaderBindingTableRecordOffset(0);
            inst.flags(VK_GEOMETRY_INSTANCE_TRIANGLE_FACING_CULL_DISABLE_BIT_KHR);
            inst.accelerationStructureReference(it.blasDeviceAddress);
        }
    }

    private Tlas buildTlas(List<TlasInstance> instances) {
        int count = instances.size();
        long instBytes = (long) count * VkAccelerationStructureInstanceKHR.SIZEOF;
        VulkanContext.AllocatedBuffer instBuf = ctx.createBuffer(instBytes,
                VK_BUFFER_USAGE_ACCELERATION_STRUCTURE_BUILD_INPUT_READ_ONLY_BIT_KHR
                        | VK_BUFFER_USAGE_SHADER_DEVICE_ADDRESS_BIT,
                VK_MEMORY_PROPERTY_HOST_VISIBLE_BIT | VK_MEMORY_PROPERTY_HOST_COHERENT_BIT,
                true, true);
        VulkanContext.AllocatedBuffer scratchBuf = null;
        try {
            writeTlasInstances(instBuf.mappedAddress(), instances);
            long instAddr = ctx.getBufferDeviceAddress(instBuf.buffer());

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
                vkGetAccelerationStructureBuildSizesKHR(ctx.device(),
                        VK_ACCELERATION_STRUCTURE_BUILD_TYPE_DEVICE_KHR,
                        buildInfo, stack.ints(count), sizes);

                VulkanContext.AllocatedBuffer storage = ctx.createBuffer(sizes.accelerationStructureSize(),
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
                vkCheck(vkCreateAccelerationStructureKHR(ctx.device(), createInfo, null, pAs),
                        "vkCreateAccelerationStructureKHR(TLAS)");
                long tlasHandle = pAs.get(0);

                long align = ctx.minScratchOffsetAlignment();
                scratchBuf = ctx.createBuffer(sizes.buildScratchSize() + align,
                        VK_BUFFER_USAGE_STORAGE_BUFFER_BIT | VK_BUFFER_USAGE_SHADER_DEVICE_ADDRESS_BIT,
                        VK_MEMORY_PROPERTY_DEVICE_LOCAL_BIT, false, true);
                long scratchAddr = alignUp(ctx.getBufferDeviceAddress(scratchBuf.buffer()), align);

                buildInfo.dstAccelerationStructure(tlasHandle);
                buildInfo.scratchData().deviceAddress(scratchAddr);

                VkAccelerationStructureBuildRangeInfoKHR.Buffer range =
                        VkAccelerationStructureBuildRangeInfoKHR.calloc(1, stack)
                                .primitiveCount(count)
                                .primitiveOffset(0)
                                .firstVertex(0)
                                .transformOffset(0);
                PointerBuffer ppRanges = stack.pointers(range);

                VkCommandBuffer cmd = ctx.beginSingleTimeCommands();
                vkCmdBuildAccelerationStructuresKHR(cmd,
                        VkAccelerationStructureBuildGeometryInfoKHR.create(buildInfo.address(), 1), ppRanges);
                recordAsBuildBarrier(cmd, stack);
                ctx.endSingleTimeCommands(cmd);

                return new Tlas(tlasHandle, storage);
            }
        } finally {
            ctx.destroyBuffer(scratchBuf);
            ctx.destroyBuffer(instBuf);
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
        if (face.vertexIds.length < 3 || face.invisible())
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
        GraphicsImage tex = face.getTexture();
        if (tex == null)
            return DEFAULT_AVG_COLOR;
        String name = tex.name();
        Colorf cached = avgColorCache.get(name);
        if (cached != null)
            return cached;
        Colorf avg = computeAverageColor(tex.rgba());
        avgColorCache.put(name, avg);
        return avg;
    }

    private Colorf cachedAverageColor(String name, boolean generated) {
        Colorf cached = avgColorCache.get(name);
        if (cached != null)
            return cached;
        GraphicsImage tex = assets.getBitmap(name, generated);
        Colorf avg = tex != null ? computeAverageColor(tex.rgba()) : DEFAULT_AVG_COLOR;
        avgColorCache.put(name, avg);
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

    static ProxyMesh buildActorProxyMesh() {
        final int segments = 10;
        final float[][] rings = {
            {0.02f, 0.56f},
            {0.35f, 0.72f},
            {0.70f, 0.86f},
            {0.84f, 0.42f},
            {0.93f, 0.48f},
        };
        int bands = rings.length - 1;
        int triCount = segments * 2 * bands + segments + segments;
        float[] pos = new float[triCount * 9];
        float[] norm = new float[triCount * 3];
        int[] ti = {0};

        // Precompute ring vertices.
        float[][] rx = new float[rings.length][segments];
        float[][] ry = new float[rings.length][segments];
        for (int r = 0; r < rings.length; r++) {
            float rad = rings[r][1];
            for (int s = 0; s < segments; s++) {
                double ang = (2.0 * Math.PI * s) / segments;
                rx[r][s] = (float) Math.cos(ang) * rad;
                ry[r][s] = (float) Math.sin(ang) * rad;
            }
        }

        // Side bands.
        for (int r = 0; r < bands; r++) {
            float z0 = rings[r][0];
            float z1 = rings[r + 1][0];
            float midZ = (z0 + z1) * 0.5f;
            for (int s = 0; s < segments; s++) {
                int ns = (s + 1) % segments;
                appendProxyTri(pos, norm, ti,
                        rx[r][s], ry[r][s], z0,
                        rx[r][ns], ry[r][ns], z0,
                        rx[r + 1][ns], ry[r + 1][ns], z1,
                        0.0f, 0.0f, midZ);
                appendProxyTri(pos, norm, ti,
                        rx[r][s], ry[r][s], z0,
                        rx[r + 1][ns], ry[r + 1][ns], z1,
                        rx[r + 1][s], ry[r + 1][s], z1,
                        0.0f, 0.0f, midZ);
            }
        }

        // Top dome cap.
        int topRing = rings.length - 1;
        float topZ = rings[topRing][0];
        for (int s = 0; s < segments; s++) {
            int ns = (s + 1) % segments;
            appendProxyTri(pos, norm, ti,
                    rx[topRing][s], ry[topRing][s], topZ,
                    rx[topRing][ns], ry[topRing][ns], topZ,
                    0.0f, 0.0f, 1.0f,
                    0.0f, 0.0f, 0.85f);
        }

        // Bottom cap.
        float botZ = rings[0][0];
        for (int s = 0; s < segments; s++) {
            int ns = (s + 1) % segments;
            appendProxyTri(pos, norm, ti,
                    rx[0][ns], ry[0][ns], botZ,
                    rx[0][s], ry[0][s], botZ,
                    0.0f, 0.0f, botZ,
                    0.0f, 0.0f, 0.5f);
        }

        return new ProxyMesh(pos, norm, ti[0]);
    }

    private static void appendProxyTri(float[] pos, float[] norm, int[] triIdx,
            float x0, float y0, float z0,
            float x1, float y1, float z1,
            float x2, float y2, float z2,
            float refX, float refY, float refZ) {
        float ux = x1 - x0, uy = y1 - y0, uz = z1 - z0;
        float vx = x2 - x0, vy = y2 - y0, vz = z2 - z0;
        float nx = uy * vz - uz * vy;
        float ny = uz * vx - ux * vz;
        float nz = ux * vy - uy * vx;
        float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (len > 1e-6f) {
            nx /= len;
            ny /= len;
            nz /= len;
        } else {
            nx = 0.0f;
            ny = 0.0f;
            nz = 1.0f;
        }
        float cx = (x0 + x1 + x2) / 3.0f - refX;
        float cy = (y0 + y1 + y2) / 3.0f - refY;
        float cz = (z0 + z1 + z2) / 3.0f - refZ;
        if (nx * cx + ny * cy + nz * cz < 0.0f) {
            nx = -nx;
            ny = -ny;
            nz = -nz;
            float tx = x1, ty = y1, tz = z1;
            x1 = x2; y1 = y2; z1 = z2;
            x2 = tx; y2 = ty; z2 = tz;
        }
        int i = triIdx[0]++;
        int p = i * 9;
        pos[p] = x0; pos[p + 1] = y0; pos[p + 2] = z0;
        pos[p + 3] = x1; pos[p + 4] = y1; pos[p + 5] = z1;
        pos[p + 6] = x2; pos[p + 7] = y2; pos[p + 8] = z2;
        int n = i * 3;
        norm[n] = nx; norm[n + 1] = ny; norm[n + 2] = nz;
    }

    static boolean shouldCastDecorationShadow(LevelDecoration decor, DecorationData desc) {
        if (decor == null || desc == null || decor.uDecorationDescID == DecorationId.DECORATION_NULL)
            return false;
        if (decor.uFlags.has(LevelDecorationFlag.LEVEL_DECORATION_INVISIBLE)
                || decor.uFlags.has(LevelDecorationFlag.LEVEL_DECORATION_OBELISK_CHEST)) {
            return false;
        }
        if (desc.uFlags.hasAny(Flags.of(
                DecorationDataFlag.DECORATION_DATA_DONT_DRAW,
                DecorationDataFlag.DECORATION_DATA_MARKER,
                DecorationDataFlag.DECORATION_DATA_EMITS_FIRE,
                DecorationDataFlag.DECORATION_DATA_EMITS_SMOKE))) {
            return false;
        }
        return desc.uLightRadius <= 0;
    }

    static DecorationProfile extractDecorationProfile(RgbaImage img, float scale) {
        return extractDecorationProfile(img, scale, null);
    }

    static DecorationProfile extractDecorationProfile(RgbaImage img, float scale, Color[] palette) {
        if (img == null || img.isEmpty() || scale <= 0.0f)
            return null;
        int w = img.width();
        int h = img.height();
        int[] pixels = img.pixels();
        float[] rowHalfWidth = new float[h];
        int[] rowOpaqueCount = new int[h];
        int firstOpaqueRow = -1;
        int lastOpaqueRow = -1;
        double rSum = 0.0;
        double gSum = 0.0;
        double bSum = 0.0;
        int colorCount = 0;

        for (int y = 0; y < h; y++) {
            int rowOff = img.rowOffset(y);
            int minX = w;
            int maxX = -1;
            int count = 0;
            for (int x = 0; x < w; x++) {
                int p = pixels[rowOff + x];
                int a = (p >>> 24) & 0xFF;
                if (a >= 128) {
                    if (x < minX)
                        minX = x;
                    if (x > maxX)
                        maxX = x;
                    count++;
                }
                if (a > 0) {
                    int rByte = p & 0xFF;
                    if (palette != null && rByte < palette.length && palette[rByte] != null) {
                        Color c = palette[rByte];
                        rSum += c.r() / 255.0;
                        gSum += c.g() / 255.0;
                        bSum += c.b() / 255.0;
                    } else {
                        rSum += rByte / 255.0;
                        gSum += ((p >>> 8) & 0xFF) / 255.0;
                        bSum += ((p >>> 16) & 0xFF) / 255.0;
                    }
                    colorCount++;
                }
            }
            rowOpaqueCount[y] = count;
            if (count > 0) {
                if (firstOpaqueRow == -1)
                    firstOpaqueRow = y;
                lastOpaqueRow = y;
                rowHalfWidth[y] = Math.min(0.5f * (maxX - minX + 1), 0.62f * count);
            }
        }

        if (firstOpaqueRow == -1)
            return null;

        int span = lastOpaqueRow - firstOpaqueRow + 1;
        float[] zLevels = new float[DECORATION_RING_COUNT];
        float[] radii = new float[DECORATION_RING_COUNT];

        for (int k = 0; k < DECORATION_RING_COUNT; k++) {
            int topFrac = ((DECORATION_RING_COUNT - 1 - k) * span) / DECORATION_RING_COUNT;
            int botFrac = ((DECORATION_RING_COUNT - k) * span) / DECORATION_RING_COUNT - 1;
            int yStart = firstOpaqueRow + topFrac;
            int yEnd = Math.max(yStart, firstOpaqueRow + botFrac);

            float sumW = 0.0f;
            int nRows = 0;
            for (int y = yStart; y <= yEnd; y++) {
                if (rowOpaqueCount[y] > 0) {
                    sumW += rowHalfWidth[y];
                    nRows++;
                }
            }
            radii[k] = nRows > 0 ? Math.max(2.0f, (sumW / nRows) * scale * 0.90f) : 2.0f;

            float z;
            if (k == 0) {
                z = Math.max(2.0f, (h - 1 - yEnd) * scale);
            } else if (k == DECORATION_RING_COUNT - 1) {
                z = (h - firstOpaqueRow) * scale;
            } else {
                z = (h - 0.5f * (yStart + yEnd)) * scale;
            }
            if (k > 0 && z <= zLevels[k - 1])
                z = zLevels[k - 1] + Math.max(1.0f, scale * 0.25f);
            zLevels[k] = z;
        }

        Colorf avg = colorCount > 0
                ? new Colorf((float) (rSum / colorCount), (float) (gSum / colorCount), (float) (bSum / colorCount))
                : DEFAULT_FOLIAGE_COLOR;
        return new DecorationProfile(zLevels, radii, avg);
    }

    static DecorationProfile fallbackTreeProfile(float radius, float height) {
        float r = Math.max(8.0f, radius);
        float h = Math.max(28.0f, height);
        float[] zLevels = {2.0f, 0.15f * h, 0.30f * h, 0.42f * h, 0.55f * h, 0.78f * h, 0.98f * h};
        float[] radii = {0.20f * r, 0.20f * r, 0.20f * r, 0.72f * r, 0.95f * r, 0.68f * r, 0.15f * r};
        return new DecorationProfile(zLevels, radii, DEFAULT_FOLIAGE_COLOR);
    }

    private static void appendDecorationGeometry(List<LevelDecoration> decorations,
            FloatArrayBuilder posOut, TriArrayBuilder triOut) {
        if (decorations == null || decorations.isEmpty()
                || DecorationTable.pDecorationTable == null
                || SpriteFrameTable.pSpriteFrameTable == null) {
            return;
        }
        boolean useSeasons = Engine.engine != null
                && Engine.engine.config.graphics.SeasonsChange.value()
                && Party.pParty != null;
        boolean addMoreLights = Engine.engine != null
                && Engine.engine.config.graphics.AddMoreLights.value();
        int month = useSeasons ? Party.pParty.uCurrentMonth : 0;
        Duration zeroTime = new Duration();
        Map<DecorationId, DecorationProfile> profileCache = new EnumMap<>(DecorationId.class);
        Set<DecorationId> skippedIds = new HashSet<>();

        for (LevelDecoration decor : decorations) {
            if (decor == null)
                continue;
            DecorationId id = decor.uDecorationDescID;
            if (id == DecorationId.DECORATION_NULL || skippedIds.contains(id))
                continue;
            DecorationData desc = DecorationTable.pDecorationTable.decoration(id);
            if (!shouldCastDecorationShadow(decor, desc))
                continue;
            if (addMoreLights && OutdoorLocation.lightEmittingDecorations.contains(id)) {
                skippedIds.add(id);
                continue;
            }

            DecorationProfile profile = profileCache.get(id);
            if (profile == null) {
                SpriteFrame frame = null;
                if (desc.uSpriteID >= 0 && desc.uSpriteID < SpriteFrameTable.pSpriteFrameTable.pSpriteSFrames.size()) {
                    frame = useSeasons
                            ? SpriteFrameTable.levelDecorationChangeSeason(desc, zeroTime, month)
                            : SpriteFrameTable.pSpriteFrameTable.getFrame(desc.uSpriteID, zeroTime);
                }
                if (frame != null && ("null".equals(frame.textureName) || frame.glowRadius > 0)) {
                    skippedIds.add(id);
                    continue;
                }
                String name = desc.internalName != null ? desc.internalName.toLowerCase(java.util.Locale.ROOT) : "";
                boolean isFoliage = name.startsWith("tree") || name.startsWith("bush");
                if (frame != null && frame.sprites[0] != null) {
                    Color[] palette = null;
                    if (frame.paletteId > 0 && Engine.engine != null && Engine.engine.resources() != null) {
                        var pal = Engine.engine.resources().palette(frame.paletteId);
                        if (pal != null)
                            palette = pal.colors;
                    }
                    profile = extractDecorationProfile(frame.sprites[0].rgba(), frame.scale, palette);
                } else if (name.startsWith("tree") && desc.uDecorationHeight > 0) {
                    float fallbackRadius = desc.uRadius > 0 ? desc.uRadius * 1.6f : desc.uDecorationHeight * 0.35f;
                    profile = fallbackTreeProfile(fallbackRadius, desc.uDecorationHeight);
                }
                if (profile == null) {
                    skippedIds.add(id);
                    continue;
                }
                boolean validSize = isFoliage
                        ? (profile.height() >= 28.0f && profile.maxRadius() >= 8.0f)
                        : (!desc.uFlags.has(DecorationDataFlag.DECORATION_DATA_MOVE_THROUGH)
                                && profile.height() >= 40.0f && profile.maxRadius() >= 12.0f);
                if (!validSize) {
                    skippedIds.add(id);
                    continue;
                }
                profileCache.put(id, profile);
            }

            appendRevolvedProfile(profile, decor.vPosition.x(), decor.vPosition.y(), decor.vPosition.z(),
                    DECORATION_SEGMENTS, posOut, triOut);
        }
    }

    private static void appendRevolvedProfile(DecorationProfile profile, float tx, float ty, float tz,
            int segments, FloatArrayBuilder posOut, TriArrayBuilder triOut) {
        int rings = profile.zLevels.length;
        float[][] rx = new float[rings][segments];
        float[][] ry = new float[rings][segments];
        for (int r = 0; r < rings; r++) {
            float rad = profile.radii[r];
            for (int s = 0; s < segments; s++) {
                double ang = (2.0 * Math.PI * s) / segments;
                rx[r][s] = tx + (float) Math.cos(ang) * rad;
                ry[r][s] = ty + (float) Math.sin(ang) * rad;
            }
        }
        Colorf albedo = profile.avgColor;
        for (int r = 0; r < rings - 1; r++) {
            float z0 = tz + profile.zLevels[r];
            float z1 = tz + profile.zLevels[r + 1];
            float midZ = (z0 + z1) * 0.5f;
            for (int s = 0; s < segments; s++) {
                int ns = (s + 1) % segments;
                appendWorldTri(posOut, triOut, albedo,
                        rx[r][s], ry[r][s], z0,
                        rx[r][ns], ry[r][ns], z0,
                        rx[r + 1][ns], ry[r + 1][ns], z1,
                        tx, ty, midZ);
                appendWorldTri(posOut, triOut, albedo,
                        rx[r][s], ry[r][s], z0,
                        rx[r + 1][ns], ry[r + 1][ns], z1,
                        rx[r + 1][s], ry[r + 1][s], z1,
                        tx, ty, midZ);
            }
        }
        float topZ = tz + profile.zLevels[rings - 1];
        float botZ = tz + profile.zLevels[0];
        float refMidZ = (topZ + botZ) * 0.5f;
        for (int s = 0; s < segments; s++) {
            int ns = (s + 1) % segments;
            appendWorldTri(posOut, triOut, albedo,
                    rx[rings - 1][s], ry[rings - 1][s], topZ,
                    rx[rings - 1][ns], ry[rings - 1][ns], topZ,
                    tx, ty, topZ,
                    tx, ty, refMidZ);
            appendWorldTri(posOut, triOut, albedo,
                    rx[0][ns], ry[0][ns], botZ,
                    rx[0][s], ry[0][s], botZ,
                    tx, ty, botZ,
                    tx, ty, refMidZ);
        }
    }

    private static void appendWorldTri(FloatArrayBuilder posOut, TriArrayBuilder triOut, Colorf albedo,
            float x0, float y0, float z0,
            float x1, float y1, float z1,
            float x2, float y2, float z2,
            float refX, float refY, float refZ) {
        float ux = x1 - x0, uy = y1 - y0, uz = z1 - z0;
        float vx = x2 - x0, vy = y2 - y0, vz = z2 - z0;
        float nx = uy * vz - uz * vy;
        float ny = uz * vx - ux * vz;
        float nz = ux * vy - uy * vx;
        float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (len > 1e-6f) {
            nx /= len;
            ny /= len;
            nz /= len;
        } else {
            nx = 0.0f;
            ny = 0.0f;
            nz = 1.0f;
        }
        float cx = (x0 + x1 + x2) / 3.0f - refX;
        float cy = (y0 + y1 + y2) / 3.0f - refY;
        float cz = (z0 + z1 + z2) / 3.0f - refZ;
        if (nx * cx + ny * cy + nz * cz < 0.0f) {
            nx = -nx;
            ny = -ny;
            nz = -nz;
            float tx = x1, ty = y1, tz = z1;
            x1 = x2; y1 = y2; z1 = z2;
            x2 = tx; y2 = ty; z2 = tz;
        }
        posOut.addVec3(x0, y0, z0);
        posOut.addVec3(x1, y1, z1);
        posOut.addVec3(x2, y2, z2);
        triOut.add(albedo, 0.0f, nx, ny, nz, 0.0f);
    }

    static List<ActorShadowProxy> collectActorShadowProxies(List<Actor> actors) {
        if (actors == null || actors.isEmpty())
            return List.of();
        List<ActorShadowProxy> out = new ArrayList<>(actors.size());
        for (Actor actor : actors) {
            if (actor == null
                    || actor.aiState == AIState.Removed
                    || actor.aiState == AIState.Disabled
                    || actor.aiState == AIState.Materializing) {
                continue;
            }
            float r = Math.max(8.0f, actor.radius);
            float h = Math.max(16.0f, actor.height);
            SpellBuff shrink = actor.buffs != null ? actor.buffs.get(ActorBuff.ACTOR_BUFF_SHRINK) : null;
            if (shrink != null && shrink.active() && shrink.power > 0) {
                r /= shrink.power;
                h /= shrink.power;
            }
            if (actor.aiState == AIState.Dead) {
                h *= 0.14f;
                r *= 1.10f;
            } else if (actor.aiState == AIState.Dying
                    && actor.currentActionLength != null && actor.currentActionLength.ticks() > 0) {
                float t = Math.clamp((float) actor.currentActionTime.ticks()
                        / (float) actor.currentActionLength.ticks(), 0.0f, 1.0f);
                h *= (1.0f - 0.86f * t);
                r *= (1.0f + 0.10f * t);
            } else if (actor.aiState == AIState.Rising
                    && actor.currentActionLength != null && actor.currentActionLength.ticks() > 0) {
                float t = Math.clamp((float) actor.currentActionTime.ticks()
                        / (float) actor.currentActionLength.ticks(), 0.0f, 1.0f);
                h *= (0.14f + 0.86f * t);
                r *= (1.10f - 0.10f * t);
            }
            if (r < 1.0f || h < 1.0f)
                continue;
            out.add(new ActorShadowProxy(actor.pos.x(), actor.pos.y(), actor.pos.z(), r, h));
        }
        return out;
    }

    static long computeActorHash(List<ActorShadowProxy> proxies) {
        long hash = 1469598103934665603L;
        hash = (hash ^ proxies.size()) * 1099511628211L;
        for (ActorShadowProxy p : proxies) {
            hash = (hash ^ Math.round(p.x * 4.0f)) * 1099511628211L;
            hash = (hash ^ Math.round(p.y * 4.0f)) * 1099511628211L;
            hash = (hash ^ Math.round(p.z * 4.0f)) * 1099511628211L;
            hash = (hash ^ Math.round(p.radius * 4.0f)) * 1099511628211L;
            hash = (hash ^ Math.round(p.height * 4.0f)) * 1099511628211L;
        }
        return hash;
    }

    private static long alignUp(long value, long alignment) {
        return (value + alignment - 1) & ~(alignment - 1);
    }

    private static final class FloatArrayBuilder {
        private float[] data;
        private int size = 0;

        FloatArrayBuilder(int initialCapacity) {
            data = new float[Math.max(16, initialCapacity)];
        }

        void addVec3(Vec3f v) {
            addVec3(v.x(), v.y(), v.z());
        }

        void addVec3(float x, float y, float z) {
            ensure(3);
            data[size++] = x;
            data[size++] = y;
            data[size++] = z;
        }

        float[] toArray() {
            return data;
        }

        private void ensure(int extra) {
            if (size + extra > data.length)
                data = java.util.Arrays.copyOf(data, Math.max(data.length * 2, size + extra));
        }
    }

    private static final class TriArrayBuilder {
        private float[] data;
        int count = 0;

        TriArrayBuilder(int initialTris) {
            data = new float[Math.max(16, initialTris) * 8];
        }

        void add(Colorf albedo, float flag, Vec3f normal, float emit) {
            add(albedo, flag, normal.x(), normal.y(), normal.z(), emit);
        }

        void add(Colorf albedo, float flag, float nx, float ny, float nz, float emit) {
            int offset = count * 8;
            if (offset + 8 > data.length)
                data = java.util.Arrays.copyOf(data, Math.max(data.length * 2, offset + 8));
            data[offset] = albedo.r();
            data[offset + 1] = albedo.g();
            data[offset + 2] = albedo.b();
            data[offset + 3] = flag;
            data[offset + 4] = nx;
            data[offset + 5] = ny;
            data[offset + 6] = nz;
            data[offset + 7] = emit;
            count++;
        }

        void copyTo(ByteBuffer dst) {
            for (int i = 0; i < count * 8; i++)
                dst.putFloat(data[i]);
        }
    }
}

package dev.dubhe.anvilcraft.client.renderer.blockentity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.anvilcraft.lib.v2.rendering.ALROptimizations;
import dev.anvilcraft.lib.v2.rendering.ALRPostEffects;
import dev.anvilcraft.lib.v2.rendering.optimization.occlusion.OcclusionCuller;
import dev.anvilcraft.lib.v2.rendering.optimization.occlusion.OcclusionKey;
import dev.anvilcraft.lib.v2.rendering.optimization.occlusion.OcclusionSubmitNodeStorage;
import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.api.rendering.BlockStateModelTessellateState;
import dev.dubhe.anvilcraft.block.cfa.CelestialForgingAnvilBlock;
import dev.dubhe.anvilcraft.block.entity.CelestialForgingAnvilBlockEntity;
import dev.dubhe.anvilcraft.block.entity.celestial.CelestialBodyClass;
import dev.dubhe.anvilcraft.block.entity.celestial.CelestialBodyData;
import dev.dubhe.anvilcraft.block.entity.celestial.CelestialRefactorOption;
import dev.dubhe.anvilcraft.block.entity.celestial.CelestialRefactorRegistry;
import dev.dubhe.anvilcraft.block.entity.celestial.GiantPlanetData;
import dev.dubhe.anvilcraft.block.entity.celestial.RingType;
import dev.dubhe.anvilcraft.block.entity.celestial.RockyPlanetData;
import dev.dubhe.anvilcraft.block.entity.celestial.SpecialCelestialBodyData;
import dev.dubhe.anvilcraft.block.entity.celestial.StarData;
import dev.dubhe.anvilcraft.block.entity.celestial.StellarTerminal;
import dev.dubhe.anvilcraft.block.entity.celestial.StellarVisualState;
import dev.dubhe.anvilcraft.client.AnvilCraftClient;
import dev.dubhe.anvilcraft.client.init.ModRenderTypes;
import dev.dubhe.anvilcraft.client.renderer.RenderState;
import dev.dubhe.anvilcraft.client.renderer.blockentity.celestial.CelestialBodyRenderer;
import dev.dubhe.anvilcraft.client.renderer.blockentity.celestial.CelestialBodyTextureBakery;
import dev.dubhe.anvilcraft.client.renderer.blockentity.celestial.CelestialModelGeometry;
import dev.dubhe.anvilcraft.client.renderer.blockentity.celestial.PlanetAtmosphereRenderer;
import dev.dubhe.anvilcraft.client.renderer.blockentity.celestial.StellarEmissionRenderer;
import dev.dubhe.anvilcraft.client.renderer.blockentity.celestial.StellarEnvelopeRenderer;
import dev.dubhe.anvilcraft.client.renderer.blockentity.celestial.StellarRadiance;
import dev.dubhe.anvilcraft.client.renderer.blockentity.state.CFARenderState;
import dev.dubhe.anvilcraft.client.support.FeatureRendererSupport;
import dev.dubhe.anvilcraft.config.AnvilCraftClientConfig;
import dev.dubhe.anvilcraft.init.ModMegastructures;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.object.skull.SkullModelBase;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.SkullBlockRenderer;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.block.SkullBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.model.standalone.StandaloneModelKey;
import org.joml.Matrix4f;
import org.jspecify.annotations.Nullable;

import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 锻星砧的世界内渲染器
 * 负责束星环骨骼层级、红石驱动的平滑缩放、天体自转、动态行星贴图、恒星颜色与光晕、
 * 大气层、天体环、托举光束以及超新星闪光和放射光束。
 */
@SuppressWarnings({"checkstyle:VariableDeclarationUsageDistance", "UnstableApiUsage"})
public class CFARenderer implements BlockEntityRenderer<CelestialForgingAnvilBlockEntity, CFARenderState> {
    private final @Nullable SkullModelBase playerHeadModel;
    private final RandomSource supernovaRandom = RandomSource.create();
    // ==================== 束星环模型 ====================
    public static final StandaloneModelKey<BlockStateModel> RING1 = key("CFA Ring 1");
    public static final StandaloneModelKey<BlockStateModel> RING2 = key("CFA Ring 2");
    public static final StandaloneModelKey<BlockStateModel> RING3 = key("CFA Ring 3");
    public static final StandaloneModelKey<BlockStateModel> RING4 = key("CFA Ring 4");
    public static final StandaloneModelKey<BlockStateModel> RING5 = key("CFA Ring 5");
    public static final StandaloneModelKey<BlockStateModel> RING6 = key("CFA Ring 6");
    // ==================== 巨构模型 ====================
    private static final Map<Identifier, StandaloneModelKey<BlockStateModel>> MEGASTRUCTURE_MODELS =
        new ConcurrentHashMap<>();
    public static final StandaloneModelKey<BlockStateModel> R1_EXCAVATOR = getMegastructureModel(
        AnvilCraft.of("block/celestial_forging_anvil_ring_1_excavator"));
    public static final StandaloneModelKey<BlockStateModel> R1_EXCAVATOR_OFF = key("CFA Ring 1 Excavator Off");
    public static final StandaloneModelKey<BlockStateModel> R1_EXTRACTOR = getMegastructureModel(
        AnvilCraft.of("block/celestial_forging_anvil_ring_1_exctractor"));
    public static final StandaloneModelKey<BlockStateModel> R2_EXTRACTOR = getMegastructureModel(
        AnvilCraft.of("block/celestial_forging_anvil_ring_2_exctractor"));
    public static final StandaloneModelKey<BlockStateModel> R1_ECO_STATION = getMegastructureModel(
        AnvilCraft.of("block/celestial_forging_anvil_ring_1_eco_station"));
    public static final StandaloneModelKey<BlockStateModel> R1_TEMPLE = getMegastructureModel(
        AnvilCraft.of("block/celestial_forging_anvil_ring_1_temple"));
    public static final StandaloneModelKey<BlockStateModel> R4_COLLIDER = getMegastructureModel(
        AnvilCraft.of("block/celestial_forging_anvil_ring_4_collider"));
    public static final StandaloneModelKey<BlockStateModel> R4_DYSON_SPHERE = getMegastructureModel(
        AnvilCraft.of("block/celestial_forging_anvil_ring_4_dyson_sphere"));
    public static final StandaloneModelKey<BlockStateModel> R5_DYSON_SPHERE = getMegastructureModel(
        AnvilCraft.of("block/celestial_forging_anvil_ring_5_dyson_sphere"));
    public static final StandaloneModelKey<BlockStateModel> R4_COIL = getMegastructureModel(
        AnvilCraft.of("block/celestial_forging_anvil_ring_4_coil"));
    public static final StandaloneModelKey<BlockStateModel> R4_COIL_FIX = key("CFA Ring 4 Coil Fix");
    public static final StandaloneModelKey<BlockStateModel> R4_COIL_RING = key("CFA Ring 4 Coil Ring");
    public static final StandaloneModelKey<BlockStateModel> R4_PENROSE_SPHERE = getMegastructureModel(
        AnvilCraft.of("block/celestial_forging_anvil_ring_4_penrose_sphere"));
    public static final StandaloneModelKey<BlockStateModel> R4_PENROSE_SPHERE_FIX = key("CFA Ring 4 Penrose Fix");
    public static final StandaloneModelKey<BlockStateModel> R4_PENROSE_SPHERE_LASER = key("CFA Ring 4 Penrose Laser");
    public static final StandaloneModelKey<BlockStateModel> R4_PENROSE_SPHERE_LASER_OFF = key(
        "CFA Ring 4 Penrose Laser Off");
    public static final StandaloneModelKey<BlockStateModel> R4_MATTER_DECOMPRESSOR = getMegastructureModel(
        AnvilCraft.of("block/celestial_forging_anvil_ring_4_matter_decompressor"));
    public static final StandaloneModelKey<BlockStateModel> R4_MATTER_DECOMPRESSOR_FIX = key(
        "CFA Ring 4 Decompressor Fix");
    public static final StandaloneModelKey<BlockStateModel> R4_MATTER_DECOMPRESSOR_RING = key(
        "CFA Ring 4 Decompressor Ring");
    public static final StandaloneModelKey<BlockStateModel> R4_WORMHOLE_STABILIZER = getMegastructureModel(
        AnvilCraft.of("block/celestial_forging_anvil_ring_4_wormhole_stabilizer"));
    public static final StandaloneModelKey<BlockStateModel> R5_ACCELERATOR = getMegastructureModel(
        AnvilCraft.of("block/celestial_forging_anvil_ring_5_stellar_evolution_accelerator"));
    public static final StandaloneModelKey<BlockStateModel> R6_ACCELERATOR = getMegastructureModel(
        AnvilCraft.of("block/celestial_forging_anvil_ring_6_stellar_evolution_accelerator"));
    // ==================== 天体模型 ====================
    public static final StandaloneModelKey<BlockStateModel> BODY_STAR = key("CFA Body Star");
    public static final StandaloneModelKey<BlockStateModel> BODY_NEUTRON_STAR = key("CFA Body Neutron Star");
    public static final StandaloneModelKey<BlockStateModel> BODY_NEUTRON_STAR_JET = key("CFA Body Neutron Star Jet");
    public static final StandaloneModelKey<BlockStateModel> BODY_BLACK_HOLE = key("CFA Body Black Hole");
    // 使用独立复杂模型的特殊天体。
    public static final StandaloneModelKey<BlockStateModel> BODY_PLANET_ARID = key("CFA Body Planet Arid");
    public static final StandaloneModelKey<BlockStateModel> BODY_PLANET_WET = key("CFA Body Planet Wet");
    public static final StandaloneModelKey<BlockStateModel> BODY_PLANET_BOGGY = key("CFA Body Planet Boggy");
    public static final StandaloneModelKey<BlockStateModel> BODY_PLANET_OCEANIC = key("CFA Body Planet Oceanic");
    public static final StandaloneModelKey<BlockStateModel> BODY_PLANET_ATMOSPHERELESS = key(
        "CFA Body Planet Atmosphereless");
    public static final StandaloneModelKey<BlockStateModel> BODY_PLANET_GIANT = key("CFA Body Planet Giant");
    public static final StandaloneModelKey<BlockStateModel> BODY_PLANET_OVERWORLD = key("CFA Body Planet Overworld");
    public static final StandaloneModelKey<BlockStateModel> BODY_PLANET_FLESH = key("CFA Body Planet Flesh");
    public static final StandaloneModelKey<BlockStateModel> BODY_PLANET_INTELLIGENCE = key(
        "CFA Body Planet Intelligence");
    public static final StandaloneModelKey<BlockStateModel> BODY_PLANET_SHATTERED = key("CFA Body Planet Shattered");
    public static final StandaloneModelKey<BlockStateModel> BODY_PLANET_HOLLOW = key("CFA Body Planet Hollow");
    public static final StandaloneModelKey<BlockStateModel> BODY_PLANET_ERROR = key("CFA Body Planet Error");
    private static final Map<Identifier, StandaloneModelKey<BlockStateModel>> CUSTOM_BODY_MODELS =
        new ConcurrentHashMap<>();

    private static StandaloneModelKey<BlockStateModel> key(String desc) {
        return new StandaloneModelKey<>(() -> "AnvilCraft: " + desc + " Model");
    }

    public static StandaloneModelKey<BlockStateModel> getMegastructureModel(Identifier modelLocation) {
        return MEGASTRUCTURE_MODELS.computeIfAbsent(
            modelLocation,
            location -> key("CFA Megastructure " + location)
        );
    }

    public CFARenderer(BlockEntityRendererProvider.Context context) {
        this.playerHeadModel = SkullBlockRenderer.createModel(context.entityModelSet(), SkullBlock.Types.PLAYER);
    }

    @Override
    public CFARenderState createRenderState() {
        return new CFARenderState();
    }

    // 从 1.21 同步的渲染常量。
    private static final float BEAM_BASE_Y = 1.5f;
    private static final float BEAM_INNER_HALF = 0.08f;
    private static final int BEAM_GLOW_LAYERS = 4;
    private static final float BEAM_GLOW_HALF_STEP = 0.06f;
    private static final float STAR_BLOOM_SCALE = 1.0025f;
    private static final Map<BlockPos, TractorBeamData> DEFERRED_TRACTOR_BEAMS = new LinkedHashMap<>();
    private static final float SUPERNOVA_MAX_RADIUS = 8.0f;
    private static final int SUPERNOVA_RAY_COUNT = 24;
    private static final float SUPERNOVA_RAY_LENGTH = 12.0f;
    private static final float EASTER_EGG_SCALE = 16.0f;
    // 资源包自定义天体模型无法预知尺寸，留足余量。
    private static final float SPECIAL_BODY_RADIUS = 1.5f;
    // 彩蛋模型先归一化到头颅轮廓，渲染和遮挡剔除共用同一倍率。
    private static final float EASTER_EGG_RADIUS = 0.75f;

    /// 遮挡剔除键必须跨帧保持同一实例，否则查询结果无法命中，因此按方块实体缓存。
    ///
    /// 使用身份映射：缓存键就是方块实体对象本身；方块实体被移除后，
    /// 其条目会在下一次提取时被清理。仅在渲染线程访问。
    private static final Map<CelestialForgingAnvilBlockEntity, OcclusionKey> OCCLUSION_KEYS = new IdentityHashMap<>();

    private record TractorBeamData(BlockPos pos, float beamHeight, float animationProgress, @Nullable NeutronStarRenderer neutron) {
    }

    @Override
    public void extractRenderState(
        CelestialForgingAnvilBlockEntity be,
        CFARenderState state,
        float partialTicks,
        Vec3 cameraPosition,
        ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress
    ) {
        this.extractState(be, state, partialTicks, cameraPosition, breakProgress, false);
    }

    public void extractItemState(CelestialForgingAnvilBlockEntity be, CFARenderState state, boolean head) {
        if (head) {
            this.extractState(be, state, 0, Vec3.ZERO, null, true);
        } else {
            state.blockPos = BlockPos.ZERO;
            state.setOcclusionKey(null);
            state.setRenderBounds(null);
            state.setBodyOnlyItem(true);
            state.setStellarEvent(null);
            state.setStellarEventProgress(0);
            state.setBodyData(be.getCelestialBodyData());
            state.setStellarVisual(be.getStellarVisualState(0));
            this.extractBody(be, state, 0, true);
        }
    }

    private void extractState(
        CelestialForgingAnvilBlockEntity be,
        CFARenderState state,
        float partialTicks,
        Vec3 cameraPosition,
        ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress,
        boolean itemDisplay
    ) {
        BlockEntityRenderer.super.extractRenderState(be, state, partialTicks, cameraPosition, breakProgress);
        state.setBodyOnlyItem(false);
        state.setOcclusionKey(null);
        state.setRenderBounds(null);
        float renderTime = be.getLevel() == null ? 0 : be.getLevel().getGameTime() % 1_200_000L
                                                       + Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(
            true);
        float rot = itemDisplay ? renderTime * 3 / (1 + be.getRedstoneSignal() * 0.4F)
            : be.getRotation() + (be.getRotation() - be.getPreRotation()) * partialTicks;
        state.setRotation(rot);
        boolean isAmplify = be.isAmplify();
        state.setAmplified(isAmplify);

        CelestialBodyData bodyData = be.getCelestialBodyData();
        state.setBodyData(bodyData);

        // 红石信号从 0 到 15 线性放大到源版完整尺寸。
        int redstoneSignal = be.getRedstoneSignal();
        float redstoneFactor = redstoneSignal / 15.0F;
        state.setRedstoneFactor(redstoneFactor);

        var evolution = be.getStellarEvolutionState();
        var visual = bodyData instanceof StarData && evolution != null ? be.getStellarVisualState(partialTicks) : null;
        var event = visual == null ? null : be.getStellarEventProfile();
        state.setStellarVisual(visual);
        state.setStellarEvent(event);
        state.setStellarEventProgress(event == null ? 0 : be.getStellarEventProgress(partialTicks));
        float rawBodyScale = bodyData == null ? 2.0F : bodyData.bodyScale();
        float structuralBodyScale = rawBodyScale;
        if (visual != null && be.getEvolutionTrack() != null) {
            structuralBodyScale = be.getStellarStructuralBodyScale(partialTicks);
            rawBodyScale = be.getStellarPulsatingBodyScale(partialTicks);
        }
        float fullRingScale = visual == null ? CelestialBodyData.ringSystemScale(bodyData, isAmplify)
            : CelestialBodyData.ringSystemScaleForVisualBodyScale(structuralBodyScale);
        float fullCenterY = visual == null ? CelestialBodyData.dynamicCenterY(bodyData, isAmplify)
            : CelestialBodyData.centerYForRingScale(fullRingScale, isAmplify);
        float baseRingScale = 6.0f;
        float baseCenterY = isAmplify ? 6.5f : 4.5f;
        float ringScale = baseRingScale + (fullRingScale - baseRingScale) * redstoneFactor;
        float centerY = baseCenterY + (fullCenterY - baseCenterY) * redstoneFactor;

        float bodyScaleMultiplier = 2.0f;
        if (bodyData != null) {
            float fullBodyScale = rawBodyScale * CelestialBodyData.BODY_SCALE_FACTOR;
            bodyScaleMultiplier = rawBodyScale + (fullBodyScale - rawBodyScale) * redstoneFactor;
        }

        if (visual != null && evolution != null && (evolution.isActive()
            || be.getEvolutionTrack() != null && be.getEvolutionTrack().definition().terminal().kind() == StellarTerminal.Kind.KEEP)) {
            float eventReach = event == null ? 1.0F : Math.max(1.0F, event.maxCoreRadius());
            float peakBodyScale = structuralBodyScale
                * (1 + (CelestialBodyData.BODY_SCALE_FACTOR - 1) * redstoneFactor) * eventReach;
            ringScale = Math.max(ringScale, CelestialBodyData.ringScaleForRenderedBodyScale(peakBodyScale));
            centerY = Math.max(centerY, CelestialBodyData.centerYForRingScale(ringScale, isAmplify));
        }
        // 在方块实体上执行与帧率无关的客户端平滑插值。
        float beamHeightTarget = 2.0f + 0.5F * redstoneSignal;
        if (itemDisplay) {
            state.setRingScale(ringScale);
            state.setCenterY(centerY);
            state.setBodyScaleMultiplier(bodyScaleMultiplier);
            state.setBeamHeight(beamHeightTarget);
        } else {
            be.updateRenderSmoothing(ringScale, centerY, bodyScaleMultiplier, beamHeightTarget);
            state.setRingScale(be.getSmoothRingScale());
            state.setCenterY(be.getSmoothCenterY());
            state.setBodyScaleMultiplier(be.getSmoothBodyScale());
            state.setBeamHeight(be.getSmoothBeamHeight());
        }

        // 基础旋转动画。
        float animProgress = be.getAnimationProgress(partialTicks);
        state.setAnimationProgress(animProgress);
        state.setAnimating(be.getAnimationTicks() > 0);
        state.setAnimationForward(be.isAnimationForward());
        CelestialBodyData prevBody = be.getAnimationPreviousBodyData();

        float rotationBoost = be.getAnimationRotationBoost(partialTicks);
        state.setBodyRotation(itemDisplay ? renderTime : (be.getBodyRotation() + partialTicks) * rotationBoost);

        // 巨构渲染状态。
        CelestialRefactorOption activeOption = be.getActiveMegastructureOption();
        Identifier megastructureId = activeOption == null ? null : activeOption.id();
        state.setActiveMegastructureRing(activeOption == null ? -1 : activeOption.ring());
        state.setActiveMegastructureRotation(
            activeOption == null ? rot : activeOption.rotation(rot, state.getBodyRotation())
        );
        state.setAuxiliaryMegastructureRing(-1);
        state.setAuxiliaryMegastructureRotation(rot);
        state.setAcceleratorActive(be.isAcceleratorActive());
        if (state.isAcceleratorActive()) {
            CelestialRefactorOption accelerator = CelestialRefactorRegistry.getOption(
                ModMegastructures.STELLAR_EVOLUTION_ACCELERATOR.getId(),
                bodyData,
                isAmplify,
                be.getPlanetaryResourceSet()
            );
            if (accelerator != null) {
                state.setAuxiliaryMegastructureRing(accelerator.ring());
                state.setAuxiliaryMegastructureRotation(accelerator.rotation(rot, state.getBodyRotation()));
            }
        }
        state.setPenroseLaserActive(be.isPenroseSphereLaserActive());
        state.setBrownDwarfDysonSphere(ModMegastructures.DYSON_SPHERE_BROWN_DWARF.getId().equals(megastructureId));
        state.setDysonSphereR4(ModMegastructures.DYSON_SPHERE_SMALL.getId().equals(megastructureId));
        state.setDysonSphereR5(ModMegastructures.DYSON_SPHERE_LARGE.getId().equals(megastructureId));
        state.setMagnetarCoil(ModMegastructures.MAGNETAR_COIL.getId().equals(megastructureId));
        state.setPenroseSphere(ModMegastructures.PENROSE_SPHERE.getId().equals(megastructureId));
        state.setMatterDecompressor(ModMegastructures.MATTER_DECOMPRESSOR.getId().equals(megastructureId));

        this.extractRings(be, state, bodyData, prevBody);
        this.extractMegastructureRings(be, state, bodyData);
        this.extractBody(be, state, partialTicks, itemDisplay);
        this.extractSupernova(be, state, partialTicks);
        if (!itemDisplay) {
            AABB renderBounds = this.getOcclusionBoundingBox(be, partialTicks);
            state.setRenderBounds(renderBounds);
            if (AnvilCraftClient.CONFIG.graphics.cfaOcclusionCulling) {
                OCCLUSION_KEYS.keySet().removeIf(CelestialForgingAnvilBlockEntity::isRemoved);
                state.setOcclusionKey(getOrCreateKey(be, renderBounds));
            }
        }
    }

    /// 解析三层机械束星环模型及其可见性，供淡入淡出过渡使用。
    private void extractRings(
        CelestialForgingAnvilBlockEntity be,
        CFARenderState state,
        @Nullable CelestialBodyData bodyData,
        @Nullable CelestialBodyData prevBody
    ) {
        boolean isAmplify = state.isAmplified();
        // 外环：普通状态使用 R3，增幅状态使用 R6。
        StandaloneModelKey<BlockStateModel> outerKey = isAmplify ? this.getRing6Model(be) : RING3;
        // 中环：普通状态使用 R2，增幅状态使用 R5。
        StandaloneModelKey<BlockStateModel> middleKey = isAmplify ? this.getRing5Model(be) : this.getRing2Model(be);
        // 内环：普通状态使用 R1，增幅状态使用 R4。
        StandaloneModelKey<BlockStateModel> innerKey = isAmplify ? this.getRing4Model(be) : this.getRing1Model(be);

        int outerIndex = isAmplify ? 6 : 3;
        int middleIndex = isAmplify ? 5 : 2;
        int innerIndex = isAmplify ? 4 : 1;

        state.setOuterRingModel(FeatureRendererSupport.createTessellation(outerKey, false));
        state.setMiddleRingModel(FeatureRendererSupport.createTessellation(middleKey, false));
        state.setInnerRingModel(FeatureRendererSupport.createTessellation(innerKey, false));
        CelestialBodyData effectiveBodyData = be.getEffectiveBodyDataForRendering();
        boolean hasMechanicalRings = !(effectiveBodyData instanceof SpecialCelestialBodyData special
            && special.isEasterEgg());
        state.setHasOuterRing(hasMechanicalRings);
        state.setHasMiddleRing(hasMechanicalRings);
        state.setHasInnerRing(hasMechanicalRings);

        state.setOuterVisibleNow(isRingVisible(outerIndex, bodyData, isAmplify));
        state.setOuterWasVisible(prevBody == null || isRingVisible(outerIndex, prevBody, isAmplify));
        state.setMiddleVisibleNow(isRingVisible(middleIndex, bodyData, isAmplify));
        state.setMiddleWasVisible(prevBody == null || isRingVisible(middleIndex, prevBody, isAmplify));
        state.setInnerVisibleNow(isRingVisible(innerIndex, bodyData, isAmplify));
        state.setInnerWasVisible(prevBody == null || isRingVisible(innerIndex, prevBody, isAmplify));

        if (!isAmplify && state.isBrownDwarfDysonSphere()) {
            state.setHasMiddleRing(false);
            state.setHasOuterRing(false);
        }
        // 特殊巨构使用随恒星同步的额外渲染层替代机械环时，隐藏骨骼层级中的对应环。
        if (isAmplify) {
            boolean anyDyson = state.isDysonSphereR4() || state.isDysonSphereR5();
            boolean isSmallStar = bodyData != null && !bodyData.usesLargeStellarRings();
            // 戴森球隐藏外环；彭罗斯球仅在加速器未工作时隐藏外环。
            boolean hideOuterForPenrose = state.isPenroseSphere() && !state.isAcceleratorActive();
            if (anyDyson || hideOuterForPenrose) {
                state.setHasOuterRing(false);
            }
            // 戴森球隐藏中环；小型恒星的彭罗斯球仅在加速器未工作时隐藏中环。
            boolean hideMiddleForPenrose = state.isPenroseSphere() && isSmallStar && !state.isAcceleratorActive();
            if (anyDyson || hideMiddleForPenrose) {
                state.setHasMiddleRing(false);
            }
            // 小型戴森球、磁星线圈、彭罗斯球和物质解压器使用恒星同步层替代 R4。
            if (state.isDysonSphereR4() || state.isMagnetarCoil()
                || state.isPenroseSphere() || state.isMatterDecompressor()) {
                state.setHasInnerRing(false);
            }
        }
    }

    /// 单层机械束星环模型的外接半径：模型顶点到模型原点的最大距离 ÷ 16，单位：格。
    ///
    /// 量自 `models/block/celestial_forging_anvil_ring_{1..6}.json`；
    /// 同层巨构变体（挖掘机、戴森球、线圈、彭罗斯球等）的外接半径均不超过该层的环模型。
    private static float ringRadius(int ring) {
        return switch (ring) {
            case 1 -> 0.336f;
            case 2 -> 0.487f;
            case 3 -> 0.708f;
            case 4 -> 0.614f;
            case 5 -> 0.796f;
            default -> 1.039f;
        };
    }

    private static float bodyRadiusFactor(
        CelestialForgingAnvilBlockEntity be,
        CelestialBodyData body,
        float partialTicks
    ) {
        float cubeRadius = (float) (Math.sqrt(3) / 2);
        if (body instanceof SpecialCelestialBodyData special) {
            return special.isEasterEgg() ? EASTER_EGG_RADIUS : SPECIAL_BODY_RADIUS;
        }
        if (body instanceof StarData star) {
            if (star.bodyClass() == CelestialBodyClass.BLACK_HOLE) return 1.414f;
            boolean neutron = star.bodyClass() == CelestialBodyClass.NEUTRON_STAR;
            var visual = be.getCelestialBodyData() instanceof StarData && be.getStellarEvolutionState() != null
                ? be.getStellarVisualState(partialTicks) : null;
            var event = visual == null ? null : be.getStellarEventProfile();
            float progress = event == null ? 0 : be.getStellarEventProgress(partialTicks);
            boolean emissive = StellarEmissionRenderer.standard()
                && Minecraft.getInstance().getModelManager().getStandaloneModel(getStarModelKey(star)) != null;
            float factor = neutron ? 0.406f : 1.54f * cubeRadius;
            if (emissive) {
                float temperature = visual == null
                    ? StellarVisualState.temperatureForSurfaceClass(
                    star.bodyClass(), star.energy()) : visual.temperature();
                float luminosity = visual == null ? Math.max(0.01f, star.energy() / 32.0f) : visual.luminosity();
                float exposure = StellarRadiance.exposure(
                    temperature,
                    luminosity,
                    visual == null ? 1 : visual.emission()
                );
                float eventEmission = event == null ? 0 : event.emission(progress);
                if (eventEmission > 0) exposure = StellarRadiance.eventExposure(exposure, eventEmission);
                factor = Math.max(
                    neutron ? 0.406f : cubeRadius,
                    cubeRadius * StellarRadiance.haloScale(exposure) * (neutron ? CelestialBodyData.NEUTRON_STAR_CORE_SCALE : 1)
                );
            }
            if (neutron) {
                return Math.max(factor, NeutronStarRenderer.JET_BOUNDS);
            }
            if (visual != null) {
                float strength = visual.windStrength();
                boolean convective = "fully_convective_main_sequence".equals(visual.surfaceStyle());
                boolean radiative = "radiative_core_main_sequence".equals(visual.surfaceStyle());
                if (strength > 0 || convective || radiative) {
                    int shells = strength > 0 ? 4 : (convective ? 3 : 1);
                    for (int shell = 0; shell < shells; shell++) {
                        float flow = (visual.flowProgress() * (2 + strength * 5) + shell / (float) shells) % 1;
                        float scale = strength > 0 ? 1.05f + flow * (0.5f + strength) : 1.012f + shell * 0.014f;
                        factor = Math.max(factor, cubeRadius * scale);
                    }
                }
                if (event != null && Math.max(0, event.ejectaRadius(progress)) > 0.01f) {
                    float outer = Math.clamp(visual.ejectaRadius() / Math.max(visual.radius(), 0.01f), 1.0f, 12.0f);
                    factor = Math.max(factor, cubeRadius * outer);
                }
            }
            return factor;
        }
        float factor = cubeRadius;
        boolean atmosphere = body instanceof RockyPlanetData rocky && rocky.hasAtmosphere();
        if (atmosphere) {
            boolean vanilla = AnvilCraft.CLIENT_CONFIG.graphics.planetAtmosphereRenderMode
                == AnvilCraftClientConfig.GraphicsSettings.CelestialRenderMode.VANILLA;
            factor = vanilla ? cubeRadius * 1.125f : (float) Math.sqrt(3) * 0.6875f;
        }
        if (body instanceof GiantPlanetData giant && giant.brownDwarf()) {
            float halo = StellarEmissionRenderer.standard() ? StellarRadiance.BROWN_DWARF_HALO_SCALE : 1.15f + 2 / 3.0f * 0.25f;
            factor = Math.max(factor, cubeRadius * halo);
        }
        return factor;
    }

    /// 判断指定天体数据下的机械束星环是否可见。
    private static boolean isRingVisible(int ring, @Nullable CelestialBodyData bodyData, boolean isAmplify) {
        if (bodyData instanceof SpecialCelestialBodyData special && special.isEasterEgg()) {
            return false;
        }
        if (isAmplify) {
            return switch (ring) {
                case 4 -> bodyData == null || !bodyData.usesLargeStellarRings();
                case 5 -> true;
                case 6 -> bodyData == null || bodyData.usesLargeStellarRings();
                default -> false;
            };
        } else {
            if (bodyData == null) return ring >= 1 && ring <= 3;
            return switch (ring) {
                case 1 -> !(bodyData instanceof GiantPlanetData);
                case 2 -> true;
                case 3 -> !(bodyData instanceof RockyPlanetData) && !(bodyData instanceof SpecialCelestialBodyData);
                default -> false;
            };
        }
    }

    private StandaloneModelKey<BlockStateModel> getRing1Model(CelestialForgingAnvilBlockEntity be) {
        StandaloneModelKey<BlockStateModel> active = this.getActiveRingModel(be, 1);
        return active == null ? RING1 : active;
    }

    private StandaloneModelKey<BlockStateModel> getRing2Model(CelestialForgingAnvilBlockEntity be) {
        StandaloneModelKey<BlockStateModel> active = this.getActiveRingModel(be, 2);
        return active == null ? RING2 : active;
    }

    private StandaloneModelKey<BlockStateModel> getRing4Model(CelestialForgingAnvilBlockEntity be) {
        StandaloneModelKey<BlockStateModel> active = this.getActiveRingModel(be, 4);
        return active == null ? RING4 : active;
    }

    private StandaloneModelKey<BlockStateModel> getRing5Model(CelestialForgingAnvilBlockEntity be) {
        StandaloneModelKey<BlockStateModel> active = this.getActiveRingModel(be, 5);
        if (active != null) return active;
        StandaloneModelKey<BlockStateModel> auxiliary = this.getAcceleratorRingModel(be, 5);
        return auxiliary == null ? RING5 : auxiliary;
    }

    private StandaloneModelKey<BlockStateModel> getRing6Model(CelestialForgingAnvilBlockEntity be) {
        StandaloneModelKey<BlockStateModel> active = this.getActiveRingModel(be, 6);
        if (active != null) return active;
        StandaloneModelKey<BlockStateModel> auxiliary = this.getAcceleratorRingModel(be, 6);
        return auxiliary == null ? RING6 : auxiliary;
    }

    private @Nullable StandaloneModelKey<BlockStateModel> getActiveRingModel(
        CelestialForgingAnvilBlockEntity be,
        int ring
    ) {
        CelestialRefactorOption option = be.getActiveMegastructureOption();
        if (option == null || option.ring() != ring) return null;
        if (ModMegastructures.PLANET_EXCAVATOR.getId().equals(option.id()) && !be.isExcavatorLaserActive()) {
            return R1_EXCAVATOR_OFF;
        }
        return getMegastructureModel(option.modelLocation());
    }

    private @Nullable StandaloneModelKey<BlockStateModel> getAcceleratorRingModel(
        CelestialForgingAnvilBlockEntity be,
        int ring
    ) {
        if (!be.isAcceleratorActive()) return null;
        CelestialRefactorOption option = CelestialRefactorRegistry.getOption(
            ModMegastructures.STELLAR_EVOLUTION_ACCELERATOR.getId(),
            be.getCelestialBodyData(),
            be.isAmplify(),
            be.getPlanetaryResourceSet()
        );
        if (option == null || option.ring() != ring) return null;
        return getMegastructureModel(option.modelLocation());
    }

    /// 初始化戴森球、彭罗斯球、磁星线圈和物质解压器的恒星同步附加模型。
    private void extractMegastructureRings(
        CelestialForgingAnvilBlockEntity be,
        CFARenderState state,
        @Nullable CelestialBodyData bodyData
    ) {
        if (!state.isAmplified() || !(bodyData instanceof StarData)) return;
        if (state.isDysonSphereR4() || state.isDysonSphereR5()) {
            if (state.isDysonSphereR4()) {
                state.setR4DysonModel(FeatureRendererSupport.createTessellation(
                    R4_DYSON_SPHERE, false, false));
            }
            if (state.isDysonSphereR5()) {
                state.setR5DysonModel(FeatureRendererSupport.createTessellation(
                    R5_DYSON_SPHERE, false, false));
            }
            boolean isSmallStar = !bodyData.usesLargeStellarRings();
            state.setDysonSmallStar(isSmallStar);
            if (state.isDysonSphereR4() && isSmallStar) {
                state.setDysonOuterRingModel(FeatureRendererSupport.createTessellation(
                    this.getRing5Model(be), false, false));
            } else if (state.isDysonSphereR5() && !isSmallStar) {
                state.setDysonOuterRingModel(FeatureRendererSupport.createTessellation(
                    this.getRing6Model(be), false, false));
            }
        }
        if (state.isPenroseSphere()) {
            state.setPenroseFixModel(FeatureRendererSupport.createTessellation(
                R4_PENROSE_SPHERE_FIX, false, false));
            state.setPenroseLaserModel(FeatureRendererSupport.createTessellation(
                state.isPenroseLaserActive() ? R4_PENROSE_SPHERE_LASER : R4_PENROSE_SPHERE_LASER_OFF,
                false,
                false
            ));
        }
        if (state.isMagnetarCoil()) {
            state.setCoilFixModel(FeatureRendererSupport.createTessellation(R4_COIL_FIX, false, false));
            state.setCoilRingModel(FeatureRendererSupport.createTessellation(R4_COIL_RING, false, false));
        }
        if (state.isMatterDecompressor()) {
            state.setDecompressorFixModel(FeatureRendererSupport.createTessellation(
                R4_MATTER_DECOMPRESSOR_FIX, false, false));
            state.setDecompressorRingModel(FeatureRendererSupport.createTessellation(
                R4_MATTER_DECOMPRESSOR_RING, false, false));
        }
    }

    /// 为提交阶段解析天体模型和动态贴图。
    private void extractBody(
        CelestialForgingAnvilBlockEntity be,
        CFARenderState state,
        float partialTicks,
        boolean itemDisplay
    ) {
        CelestialBodyData effectiveBodyData = be.getEffectiveBodyDataForRendering();
        state.setEffectiveBodyData(effectiveBodyData);
        boolean canRender = effectiveBodyData != null
            && (itemDisplay || !effectiveBodyData.requiresAmplifier() || be.isAmplifierPresent());
        state.setCanRenderBody(canRender);
        if (!canRender) return;

        // 使用动态烘焙贴图的天体环。
        if (effectiveBodyData.ringType() != RingType.NONE) {
            state.setBodyRingTexture(CelestialBodyTextureBakery.getOrBakeRing(effectiveBodyData));
        }

        switch (effectiveBodyData) {
            case SpecialCelestialBodyData special when special.usesEndGatewayModel() -> state.setBodyTexture(null);
            case SpecialCelestialBodyData special when special.isPlayerHead() -> {
                if (special.playerHeadProfile() != null) {
                    ResolvableProfile profile = ResolvableProfile.CODEC
                        .parse(NbtOps.INSTANCE, special.playerHeadProfile())
                        .result()
                        .orElse(null);
                    state.setPlayerHeadProfile(profile);
                }
            }
            // 粉碎、空洞、血肉、智慧和错误天体使用独立复杂模型。
            case SpecialCelestialBodyData special when special.needsCustomModel() -> state.setComplexBodyModel(
                FeatureRendererSupport.createTessellation(
                    getSpecialBodyModel(special.getModelLocation()),
                    special.isWhiteHole(),
                    !special.isWhiteHole() && !special.isBlockEasterEgg()
                ));
            case StarData star -> {
                boolean translucent = star.bodyClass() == CelestialBodyClass.BLACK_HOLE;
                state.setBodyModel(FeatureRendererSupport.createTessellation(
                    getStarModelKey(star), translucent, false));
                if (star.bodyClass() == CelestialBodyClass.NEUTRON_STAR && !state.isBodyOnlyItem()) {
                    // 用变化的进出场倍率乘累计时间会让相位倒退，导致拖影出现在光束前方。
                    double ticks = be.getBodyRotation() + (double) partialTicks;
                    if (itemDisplay && be.getLevel() != null) {
                        // 7200 刻覆盖最慢自转的两圈和完整的磁感线周期。
                        ticks = be.getLevel().getGameTime() % 7200 + (double) Minecraft.getInstance().getDeltaTracker()
                            .getGameTimeDeltaPartialTick(true);
                    }
                    state.setNeutronRotation(NeutronStarRenderer.rotation(ticks, star.rotationSpeed()));
                    state.setNeutronFieldPhase((float) (ticks % 24 / 24));
                }
            }
            // 普通行星使用色板动态烘焙贴图。
            default -> state.setBodyTexture(CelestialBodyTextureBakery.getOrBakeBody(effectiveBodyData));
        }
    }

    /// 捕获超新星闪光的进度、帧序号和几何参数。
    private void extractSupernova(CelestialForgingAnvilBlockEntity be, CFARenderState state, float partialTicks) {
        int ticks = be.getSupernovaFlashTicks();
        state.setSupernovaFlashTicks(ticks);
        state.setSupernovaProfile(null);
        if (ticks <= 0) return;
        int total = CelestialForgingAnvilBlockEntity.SUPERNOVA_FLASH_TICKS;
        float elapsed = (total - ticks + partialTicks);
        float t = Math.clamp(elapsed / total, 0.0f, 1.0f);
        state.setSupernovaProgress(t);
        long eventSeed = be.getSupernovaEventSeed();
        state.setSupernovaSeed(eventSeed == 0L ? be.getBlockPos().asLong() ^ 0x5DEECE66DL : eventSeed);
        var profile = be.getMegastructureManager().getAcceleratorHandler().getEventProfile(be.getSupernovaProfileId());
        state.setSupernovaProfile(profile);

        float scale = be.getSupernovaScale();
        if (scale <= 0f) scale = 1.0f;
        state.setSupernovaScale(scale);
        state.setSupernovaLocalCenterY(be.getSupernovaCenterY() - be.getBlockPos().getY());

        int frame = Math.clamp((int) (t * 8.0f), 0, 7);
        state.setSupernovaFrameTexture(AnvilCraft.of("textures/particle/supernova_" + frame + ".png"));
        float expand = (float) Math.sqrt(t);
        float profileRadius = profile == null ? SUPERNOVA_MAX_RADIUS : Math.max(2.0f, profile.rayLength() * 0.65f);
        state.setSupernovaFlashRadius(profileRadius * expand * scale);
        state.setSupernovaFlashAlpha(t > 0.75f ? (1.0f - (t - 0.75f) / 0.25f) : 1.0f);
    }

    private static StandaloneModelKey<BlockStateModel> getStarModelKey(StarData star) {
        if (star.bodyClass() == CelestialBodyClass.NEUTRON_STAR) {
            return BODY_NEUTRON_STAR;
        }
        if (star.bodyClass() == CelestialBodyClass.BLACK_HOLE) {
            return BODY_BLACK_HOLE;
        }
        return BODY_STAR;
    }

    /**
     * 获取资源包天体模型对应的稳定独立模型键。
     */
    public static StandaloneModelKey<BlockStateModel> getSpecialBodyModel(Identifier modelLocation) {
        return CUSTOM_BODY_MODELS.computeIfAbsent(
            modelLocation,
            location -> key("CFA Custom Body " + location)
        );
    }

    @Override
    public void submit(CFARenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        this.submitContents(state, pose, collector, camera, false);
    }

    public void submitHeadItem(CFARenderState state, PoseStack pose, SubmitNodeCollector collector) {
        this.submitContents(
            state, pose, collector,
            Minecraft.getInstance().gameRenderer.gameRenderState().levelRenderState.cameraRenderState, true
        );
    }

    private void submitContents(
        CFARenderState state, PoseStack pose, SubmitNodeCollector collector,
        CameraRenderState camera, boolean itemDisplay
    ) {
        OcclusionSubmitNodeStorage storage = itemDisplay ? null : this.beginOcclusionRecord(state, collector);
        try {
            this.submitRecordedContents(state, pose, storage == null ? collector : storage, camera, itemDisplay);
        } finally {
            if (storage != null) {
                storage.endOcclusionRecord();
            }
        }
    }

    private void submitRecordedContents(
        CFARenderState state, PoseStack pose, SubmitNodeCollector target,
        CameraRenderState camera, boolean itemDisplay
    ) {
        float rot = state.getRotation();
        float ringScale = state.getRingScale();
        float centerY = state.getCenterY();

        int outerRing = state.isAmplified() ? 6 : 3;
        int middleRing = state.isAmplified() ? 5 : 2;
        int innerRing = state.isAmplified() ? 4 : 1;
        this.submitMechanicalRing(
            state.getOuterRingModel(),
            state.isHasOuterRing(),
            state.isOuterVisibleNow(),
            state.isOuterWasVisible(),
            outerRing,
            0,
            state,
            pose,
            target,
            centerY,
            ringScale,
            rot
        );
        this.submitMechanicalRing(
            state.getMiddleRingModel(),
            state.isHasMiddleRing(),
            state.isMiddleVisibleNow(),
            state.isMiddleWasVisible(),
            middleRing,
            1,
            state,
            pose,
            target,
            centerY,
            ringScale,
            rot
        );
        this.submitMechanicalRing(
            state.getInnerRingModel(),
            state.isHasInnerRing(),
            state.isInnerVisibleNow(),
            state.isInnerWasVisible(),
            innerRing,
            2,
            state,
            pose,
            target,
            centerY,
            ringScale,
            rot
        );

        // 提交随恒星同步的巨构环渲染层。
        this.submitMegastructureRings(state, pose, target);

        // 提交天体及其天体环。
        if (state.isCanRenderBody() && state.getEffectiveBodyData() != null) {
            this.submitCelestialBody(state, pose, target);
            this.submitCelestialRing(state, pose, target);
            if (!itemDisplay && state.getEffectiveBodyData() instanceof StarData star) {
                this.submitStarBloom(state, star, camera);
            }
        }

        // 托举光束在云层之后绘制，避免远处的云遮住光束。
        boolean showBeam = state.isCanRenderBody() && state.getBeamHeight() > 0.01f && state.getAnimationProgress() > 0.01f;
        @Nullable NeutronStarRenderer neutron = null;
        if (state.isCanRenderBody() && state.getEffectiveBodyData() instanceof StarData star
            && star.bodyClass() == CelestialBodyClass.NEUTRON_STAR
            && state.getBodyScaleMultiplier() * state.getAnimationProgress() >= 0.001f) {
            var renderer = new NeutronStarRenderer(state, star);
            // 改进透明合成会把光晕的最近深度写回主缓冲，喷流须与光晕一起合成，避免根部被裁掉。
            if (!itemDisplay && showBeam && RenderState.isEnhancedRenderingAvailable()
                && !Minecraft.getInstance().gameRenderer.useImprovedTransparency()) {
                neutron = renderer;
            } else {
                renderer.submit(pose, target);
            }
        }
        if (showBeam) {
            if (itemDisplay) {
                target.submitCustomGeometry(
                    pose, ModRenderTypes.STELLAR_BEAM,
                    (matrix, vertices) -> emitTractorBeam(
                        vertices,
                        matrix.pose(),
                        state.getBeamHeight(),
                        state.getAnimationProgress()
                    )
                );
            } else {
                DEFERRED_TRACTOR_BEAMS.put(
                    state.blockPos,
                    new TractorBeamData(state.blockPos, state.getBeamHeight(), state.getAnimationProgress(), neutron)
                );
            }
        }

        // 超新星闪光独立于当前天体，即使天体已变为残骸也继续播放。
        if (state.getSupernovaFlashTicks() > 0) {
            this.submitSupernovaFlash(state, pose, target);
        }
    }

    /// 开启遮挡剔除时为本次提交打开遮挡记录，未开启或缺少键时返回 `null`。
    @Nullable
    private OcclusionSubmitNodeStorage beginOcclusionRecord(CFARenderState state, SubmitNodeCollector collector) {
        if (!AnvilCraftClient.CONFIG.graphics.cfaOcclusionCulling) return null;
        OcclusionKey key = state.getOcclusionKey();
        AABB renderBounds = state.getRenderBounds();
        if (key == null || renderBounds == null) return null;
        key.setBoundingBox(renderBounds);
        OcclusionCuller culler = ALROptimizations.getOcclusionCuller();
        OcclusionSubmitNodeStorage storage = culler.wrapSubmitNodeStorage(collector);
        storage.beginOcclusionRecord(key);
        return storage;
    }

    /// 取出方块实体对应的遮挡剔除键，没有则创建并缓存。
    private static OcclusionKey getOrCreateKey(CelestialForgingAnvilBlockEntity be, AABB renderBounds) {
        OcclusionKey cached = OCCLUSION_KEYS.get(be);
        if (cached != null) return cached;
        // 名字供应器只捕获方块坐标，让键的名字与方块实体生命周期无关。
        BlockPos pos = be.getBlockPos();
        OcclusionKey key = new OcclusionKey(() -> "AnvilCraft/CFA@" + pos.toShortString(), renderBounds);
        OCCLUSION_KEYS.put(be, key);
        return key;
    }

    private void submitMechanicalRing(
        @Nullable BlockStateModelTessellateState model,
        boolean present,
        boolean visibleNow,
        boolean wasVisible,
        int ring,
        int depth,
        CFARenderState state,
        PoseStack pose,
        SubmitNodeCollector collector,
        float centerY,
        float ringScale,
        float baseRotation
    ) {
        pose.pushPose();
        pose.translate(0.5, centerY, 0.5);
        pose.scale(ringScale, ringScale, ringScale);
        applyMechanicalRingBone(pose, depth, this.getMegastructureRotation(state, ring, baseRotation));
        this.submitRingMaybe(model, present, visibleNow, wasVisible, state, pose, collector);
        pose.popPose();
    }

    private float getMegastructureRotation(CFARenderState state, int ring, float baseRotation) {
        if (state.getActiveMegastructureRing() == ring) {
            return state.getActiveMegastructureRotation();
        }
        if (state.getAuxiliaryMegastructureRing() == ring) {
            return state.getAuxiliaryMegastructureRotation();
        }
        return baseRotation;
    }

    private static void applyMechanicalRingBone(PoseStack pose, int depth, float rotation) {
        pose.rotateDegrees(Axis.YP, -rotation);
        pose.rotateDegrees(Axis.XP, 14.5108f);
        pose.rotateDegrees(Axis.YP, -3.8411f);
        pose.rotateDegrees(Axis.ZP, 14.5109f);
        if (depth >= 1) {
            pose.rotateDegrees(Axis.XP, 90.0f + rotation);
        }
        if (depth >= 2) {
            pose.rotateDegrees(Axis.ZP, rotation);
        }
    }

    /// 渲染机械束星环，并在可见性变化时执行淡入淡出。
    private void submitRingMaybe(
        @Nullable BlockStateModelTessellateState model,
        boolean present,
        boolean visibleNow,
        boolean wasVisible,
        CFARenderState state,
        PoseStack pose,
        SubmitNodeCollector collector
    ) {
        if (model == null || !present) return;
        if (!state.isAnimating()) {
            if (visibleNow) {
                this.tessellateModel(model, pose, collector);
            }
            return;
        }
        if (visibleNow && wasVisible) {
            this.tessellateModel(model, pose, collector);
        } else {
            if (visibleNow) {
                float scale = state.isAnimationForward() ? state.getAnimationProgress() : (1.0f - state.getAnimationProgress());
                if (scale > 0.01f) {
                    this.submitRingScaled(model, scale, pose, collector);
                }
            } else {
                if (wasVisible) {
                    float scale = state.isAnimationForward() ? (1.0f - state.getAnimationProgress()) : state.getAnimationProgress();
                    if (scale > 0.01f) {
                        this.submitRingScaled(model, scale, pose, collector);
                    }
                }
            }
        }
    }

    private void submitRingScaled(
        BlockStateModelTessellateState model,
        float scale,
        PoseStack pose,
        SubmitNodeCollector collector
    ) {
        pose.pushPose();
        pose.scale(scale, scale, scale);
        this.tessellateModel(model, pose, collector);
        pose.popPose();
    }

    private void tessellateModel(
        BlockStateModelTessellateState state,
        PoseStack poseStack,
        SubmitNodeCollector collector
    ) {
        state.submit(
            collector,
            poseStack,
            OverlayTexture.NO_OVERLAY,
            15728880,
            -1
        );
    }

    private void submitBrownDwarfDysonRings(CFARenderState state, PoseStack pose, SubmitNodeCollector collector) {
        if (state.getAnimationProgress() < 0.001F) return;
        CelestialBodyData body = state.getBodyData();
        if (body == null) return;
        float rotation = state.getBodyRotation() * CelestialBodyData.getVisualRotationSpeed(body.rotationSpeed());
        float sphereScale = 6 + (CelestialBodyData.ringSystemScale(body, false) - 6) * state.getRedstoneFactor();
        if (state.getMiddleRingModel() != null) {
            pushRing(pose, state.getCenterY(), sphereScale);
            pose.rotateDegrees(Axis.YP, rotation);
            this.tessellateModel(state.getMiddleRingModel(), pose, collector);
            pose.popPose();
        }
        if (state.getOuterRingModel() != null) {
            pushRing(pose, state.getCenterY(), state.getRingScale());
            pose.rotateDegrees(Axis.YP, rotation);
            this.tessellateModel(state.getOuterRingModel(), pose, collector);
            pose.popPose();
        }
    }

    /// 渲染戴森球、彭罗斯球、磁星线圈和物质解压器的恒星同步层。
    private void submitMegastructureRings(CFARenderState state, PoseStack pose, SubmitNodeCollector collector) {
        if (!state.isAmplified() && state.isBrownDwarfDysonSphere() && state.getBodyData() != null) {
            this.submitBrownDwarfDysonRings(state, pose, collector);
        }
        if (!state.isAmplified() || !(state.getBodyData() instanceof StarData star)) return;
        float centerY = state.getCenterY();
        float ringScale = state.getRingScale();
        float rot = state.getRotation();
        float bodyRot = state.getBodyRotation();
        float visSpeed = CelestialBodyData.getVisualRotationSpeed(star.rotationSpeed());
        float tilt = star.axialTilt();

        // 戴森球的环与恒星同步旋转，外环也使用恒星同步模型。
        if (state.isDysonSphereR4() || state.isDysonSphereR5()) {
            pushRing(pose, centerY, ringScale);
            pose.rotateDegrees(Axis.XP, tilt);
            pose.rotateDegrees(Axis.YP, bodyRot * visSpeed);
            if (state.getR4DysonModel() != null) {
                this.tessellateModel(state.getR4DysonModel(), pose, collector);
            }
            if (state.getR5DysonModel() != null) {
                this.tessellateModel(state.getR5DysonModel(), pose, collector);
            }
            pose.popPose();
            if (state.getDysonOuterRingModel() != null) {
                pushRing(pose, centerY, ringScale);
                pose.rotateDegrees(Axis.XP, tilt);
                pose.rotateDegrees(Axis.YP, bodyRot * visSpeed);
                this.tessellateModel(state.getDysonOuterRingModel(), pose, collector);
                pose.popPose();
            }
        }

        // 彭罗斯球激光层反向同步，固定层正向同步。
        if (state.isPenroseSphere()) {
            if (state.getPenroseLaserModel() != null) {
                pushRing(pose, centerY, ringScale);
                pose.rotateDegrees(Axis.XP, tilt);
                pose.rotateDegrees(Axis.YP, -bodyRot * visSpeed);
                this.tessellateModel(state.getPenroseLaserModel(), pose, collector);
                pose.popPose();
            }
            if (state.getPenroseFixModel() != null) {
                pushRing(pose, centerY, ringScale);
                pose.rotateDegrees(Axis.XP, tilt);
                pose.rotateDegrees(Axis.YP, bodyRot * visSpeed);
                this.tessellateModel(state.getPenroseFixModel(), pose, collector);
                pose.popPose();
            }
        }

        // 磁星线圈由机械旋转环和静态固定层组成。
        if (state.isMagnetarCoil()) {
            if (state.getCoilRingModel() != null) {
                pushRing(pose, centerY, ringScale);
                applyMechanicalInnerBone(pose, rot);
                this.tessellateModel(state.getCoilRingModel(), pose, collector);
                pose.popPose();
            }
            if (state.getCoilFixModel() != null) {
                pushRing(pose, centerY, ringScale);
                this.tessellateModel(state.getCoilFixModel(), pose, collector);
                pose.popPose();
            }
        }

        // 物质解压器由机械旋转环和恒星同步固定层组成。
        if (state.isMatterDecompressor()) {
            if (state.getDecompressorRingModel() != null) {
                pushRing(pose, centerY, ringScale);
                applyMechanicalInnerBone(pose, rot);
                this.tessellateModel(state.getDecompressorRingModel(), pose, collector);
                pose.popPose();
            }
            if (state.getDecompressorFixModel() != null) {
                pushRing(pose, centerY, ringScale);
                pose.rotateDegrees(Axis.XP, tilt);
                pose.rotateDegrees(Axis.YP, bodyRot * visSpeed);
                this.tessellateModel(state.getDecompressorFixModel(), pose, collector);
                pose.popPose();
            }
        }
    }

    private static void pushRing(PoseStack pose, float centerY, float ringScale) {
        pose.pushPose();
        pose.translate(0.5, centerY, 0.5);
        pose.scale(ringScale, ringScale, ringScale);
    }

    /// 应用到内层骨骼为止的完整层级变换，用于机械内环旋转。
    private static void applyMechanicalInnerBone(PoseStack pose, float rot) {
        applyMechanicalRingBone(pose, 2, rot);
    }

    // ==================== 天体渲染 ====================

    private void submitCelestialBody(CFARenderState state, PoseStack pose, SubmitNodeCollector collector) {
        CelestialBodyData bodyData = state.getEffectiveBodyData();
        if (bodyData == null) return;
        float centerY = state.getCenterY();
        float bodyRot = state.getBodyRotation();
        float animProgress = state.getAnimationProgress();

        float baseScale = state.getBodyScaleMultiplier();
        if (bodyData instanceof SpecialCelestialBodyData special) {
            if (special.isEasterEgg()) {
                baseScale *= EASTER_EGG_SCALE;
            } else if (special.isErrorPlanet()) {
                baseScale *= 0.25f;
            }
        }
        float scale = baseScale * animProgress;
        if (scale < 0.001f) return;

        pose.pushPose();
        pose.translate(0.5, centerY, 0.5);
        pose.scale(scale, scale, scale);
        pose.rotateDegrees(Axis.XP, bodyData.axialTilt());
        int visualRotation = bodyData instanceof SpecialCelestialBodyData special && special.isWhiteHole()
            ? 1 : bodyData.rotationSpeed();
        float angle = bodyData.bodyClass() == CelestialBodyClass.NEUTRON_STAR
            ? state.getNeutronRotation() : bodyRot * CelestialBodyData.getVisualRotationSpeed(visualRotation);
        pose.rotateDegrees(Axis.YP, angle);
        pose.translate(-0.5, -0.5, -0.5);

        long seed = state.blockPos.asLong();
        if (bodyData instanceof SpecialCelestialBodyData special && special.needsCustomModel()) {
            if (special.isPlayerHead()) {
                this.submitPlayerHead(state, pose, collector);
            } else {
                if (state.getComplexBodyModel() != null) {
                    this.fitEasterEggModel(special, state, pose);
                    this.tessellateModel(state.getComplexBodyModel(), pose, collector);
                }
                if (special.atmosphereColor() != null) {
                    PlanetAtmosphereRenderer.submit(
                        pose, collector, CelestialBodyRenderer.getAtmosphereColor(special.atmosphereColor()));
                }
            }
        } else if (bodyData instanceof StarData star) {
            this.submitStar(state, star, pose, collector, seed);
        } else {
            this.submitPlanet(state, bodyData, pose, collector, seed);
        }
        pose.popPose();
    }

    public void submitItemBody(
        CFARenderState state,
        AABB bounds,
        long seed,
        PoseStack pose,
        SubmitNodeCollector collector
    ) {
        CelestialBodyData body = state.getEffectiveBodyData();
        if (body == null) return;
        float scale = 0.75F / (float) Math.max(bounds.getXsize(), Math.max(bounds.getYsize(), bounds.getZsize()));
        var center = bounds.getCenter();
        pose.pushPose();
        pose.translate(0.5, 29.0 / 16, 0.5);
        pose.scale(scale, scale, scale);
        pose.rotateDegrees(Axis.XP, body.axialTilt());
        pose.translate(-center.x, -center.y, -center.z);
        if (body instanceof SpecialCelestialBodyData special && special.needsCustomModel()) {
            if (special.isPlayerHead()) {
                this.submitPlayerHead(state, pose, collector);
            } else if (state.getComplexBodyModel() != null) {
                this.fitEasterEggModel(special, state, pose);
                this.tessellateModel(state.getComplexBodyModel(), pose, collector);
            }
        } else if (body instanceof StarData star) {
            this.submitStar(state, star, pose, collector, seed);
        } else {
            this.submitPlanet(state, body, pose, collector, seed);
        }
        pose.popPose();
    }

    private void fitEasterEggModel(SpecialCelestialBodyData special, CFARenderState state, PoseStack pose) {
        if (!special.isBlockEasterEgg() || state.getComplexBodyModel() == null) {
            return;
        }
        var model = Minecraft.getInstance().getModelManager().getStandaloneModel(state.getComplexBodyModel().key());
        CelestialModelGeometry.fitToHead(pose, CelestialModelGeometry.modelBounds(model));
    }

    private void submitPlayerHead(CFARenderState state, PoseStack pose, SubmitNodeCollector collector) {
        ResolvableProfile profile = state.getPlayerHeadProfile();
        if (profile == null || this.playerHeadModel == null) return;
        pose.pushPose();
        pose.translate(0.5f, 0.25f, 0.5f);
        pose.scale(-1.0f, -1.0f, 1.0f);
        SkullBlockRenderer.submitSkull(
            0.0f,
            pose,
            collector,
            LightCoordsUtil.FULL_BRIGHT,
            this.playerHeadModel,
            Minecraft.getInstance().playerSkinRenderCache().getOrDefault(profile).renderType(),
            0,
            null
        );
        pose.popPose();
    }

    private void submitStar(
        CFARenderState state,
        StarData star,
        PoseStack pose,
        SubmitNodeCollector collector,
        long seed
    ) {
        // 黑洞保留独立模型；中子星的表面辐射与普通恒星共用。
        if (star.bodyClass() == CelestialBodyClass.BLACK_HOLE) {
            if (state.getBodyModel() != null) {
                this.tessellateModel(state.getBodyModel(), pose, collector);
            }
            return;
        }
        boolean emissive;
        if (state.getBodyModel() != null) {
            emissive = StellarEmissionRenderer.submit(
                star,
                state.getBodyModel(),
                pose,
                collector,
                state.getStellarVisual(),
                state.getStellarEvent() == null ? 0 : state.getStellarEvent().emission(state.getStellarEventProgress())
            );
        } else {
            emissive = false;
        }
        if (star.bodyClass() == CelestialBodyClass.NEUTRON_STAR) {
            if (!emissive && state.getBodyModel() != null) {
                this.tessellateModel(state.getBodyModel(), pose, collector);
            }
            return;
        }

        if (!emissive) {
            var visual = state.getStellarVisual();
            float[] rgb = visual == null ? CelestialBodyRenderer.getStarColor(star) : visual.surfaceColorComponents();
            this.submitRegularStarCore(state.getBodyModel(), rgb, pose, collector);
            float emission = visual == null ? 1.0F
                : Math.clamp(0.85F + 0.15F * (float) Math.log10(1.0F + visual.luminosity()), 0.85F, 1.25F);
            this.submitHalo(
                pose,
                collector,
                rgb[0],
                rgb[1],
                rgb[2],
                10,
                1.0F,
                0.6F,
                1.2F * emission,
                1.125F * emission
            );
        }
        if (!state.isBodyOnlyItem() && state.getStellarVisual() != null) {
            StellarEnvelopeRenderer.submit(
                pose, collector, state.getStellarVisual(), state.getStellarEvent(),
                state.getStellarEventProgress()
            );
        }
    }

    private void submitStarBloom(CFARenderState state, StarData star, CameraRenderState camera) {
        if (StellarEmissionRenderer.standard()) return;
        if (!RenderState.isEnhancedRenderingAvailable() || !RenderState.isBloomEffectEnabled()) return;
        BlockStateModelTessellateState bodyModel = state.getBodyModel();
        if (star.bodyClass().isExtreme() || bodyModel == null) return;

        float scale = state.getBodyScaleMultiplier() * state.getAnimationProgress();
        if (scale < 0.001f) return;

        float[] rgb = CelestialBodyRenderer.getStarColor(star);
        double x = state.blockPos.getX() - camera.pos.x;
        double y = state.blockPos.getY() - camera.pos.y;
        double z = state.blockPos.getZ() - camera.pos.z;
        float centerY = state.getCenterY();
        float axialTilt = star.axialTilt();
        float rotation = state.getBodyRotation() * CelestialBodyData.getVisualRotationSpeed(star.rotationSpeed());

        ALRPostEffects.getBloomPostEffect().drawBloomed((bloomCollector, bloomPose) -> {
            bloomPose.pushPose();
            bloomPose.translate(x, y, z);
            bloomPose.translate(0.5, centerY, 0.5);
            bloomPose.scale(scale, scale, scale);
            bloomPose.rotateDegrees(Axis.XP, axialTilt);
            bloomPose.rotateDegrees(Axis.YP, rotation);
            bloomPose.translate(-0.5, -0.5, -0.5);
            bloomPose.translate(0.5, 0.5, 0.5);
            bloomPose.scale(STAR_BLOOM_SCALE, STAR_BLOOM_SCALE, STAR_BLOOM_SCALE);
            bloomPose.translate(-0.5, -0.5, -0.5);
            this.submitRegularStarCore(bodyModel, rgb, bloomPose, bloomCollector);
            bloomPose.popPose();
        });
    }

    private void submitRegularStarCore(
        @Nullable BlockStateModelTessellateState bodyModel,
        float[] rgb,
        PoseStack pose,
        SubmitNodeCollector collector
    ) {
        if (bodyModel != null) {
            this.tessellateModel(bodyModel, pose, collector);
        }

        // 叠加乘法恒星颜色。
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        pose.scale(1.005f, 1.005f, 1.005f);
        pose.translate(-0.5, -0.5, -0.5);
        this.submitColorOverlay(pose, collector, rgb[0], rgb[1], rgb[2]);
        pose.popPose();
    }

    private void submitPlanet(
        CFARenderState state,
        CelestialBodyData bodyData,
        PoseStack pose,
        SubmitNodeCollector collector,
        long seed
    ) {
        if (bodyData instanceof SpecialCelestialBodyData special && special.usesEndGatewayModel()) {
            CelestialBodyRenderer.submitEndGatewayBody(pose, collector);
            return;
        }
        Identifier bodyTexture = state.getBodyTexture();
        if (bodyTexture != null) {
            collector.submitCustomGeometry(
                pose, ModRenderTypes.STAR_CUTOUT.apply(bodyTexture),
                (last, consumer) -> CelestialBodyRenderer.renderPlanetBody(
                    last,
                    consumer,
                    LightCoordsUtil.FULL_BRIGHT,
                    OverlayTexture.NO_OVERLAY
                )
            );
        }

        float[] atmosphere = null;
        if (bodyData instanceof RockyPlanetData rocky && rocky.hasAtmosphere()) {
            atmosphere = CelestialBodyRenderer.getAtmosphereColor(rocky.temperature());
        } else if (bodyData instanceof SpecialCelestialBodyData special && special.atmosphereColor() != null) {
            atmosphere = CelestialBodyRenderer.getAtmosphereColor(special.atmosphereColor());
        }
        if (atmosphere != null) {
            PlanetAtmosphereRenderer.submit(
                pose,
                collector,
                atmosphere
            );
        }

        // 褐矮星使用较弱的恒星式光晕。
        if (bodyData instanceof GiantPlanetData gp && gp.brownDwarf() && !StellarEmissionRenderer.submitBrownDwarf(
            pose,
            collector
        )) {
            float[] rgb = {1.0F, 0.3F, 0.1F};
            this.submitHalo(pose, collector, rgb[0], rgb[1], rgb[2], 3, 1.15f, 0.25f, 0.45f, 0.38f);
        }
    }

    private void submitCelestialRing(CFARenderState state, PoseStack pose, SubmitNodeCollector collector) {
        CelestialBodyData bodyData = state.getEffectiveBodyData();
        if (bodyData == null || bodyData.ringType() == RingType.NONE) return;
        Identifier ringTexture = state.getBodyRingTexture();
        if (ringTexture == null) return;

        pose.pushPose();
        pose.translate(0.5, state.getCenterY(), 0.5);
        float ringMultiplier = switch (bodyData) {
            case RockyPlanetData rp -> 1.35f;
            case GiantPlanetData gp -> 1.3f;
            default -> 1.4f;
        };
        float ringScale = state.getBodyScaleMultiplier() * ringMultiplier * state.getAnimationProgress();
        if (ringScale < 0.001f) {
            pose.popPose();
            return;
        }
        pose.scale(ringScale, ringScale, ringScale);
        pose.rotateDegrees(Axis.XP, bodyData.axialTilt());
        pose.rotateDegrees(Axis.YP,
            state.getBodyRotation() * CelestialBodyData.getVisualRotationSpeed(bodyData.rotationSpeed()));
        pose.translate(-0.5, -0.5, -0.5);

        collector.submitCustomGeometry(
            pose, ModRenderTypes.CELESTIAL_RING.apply(ringTexture),
            (last, consumer) -> CelestialBodyRenderer.renderRing(
                last, consumer, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY)
        );
        pose.popPose();
    }

    private void submitColorOverlay(PoseStack pose, SubmitNodeCollector collector, float r, float g, float b) {
        collector.submitCustomGeometry(
            pose, ModRenderTypes.STAR_COLOR_OVERLAY,
            (last, consumer) -> CelestialBodyRenderer.renderColorCube(
                last, consumer, r, g, b, 1.0f, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY)
        );
    }

    private void submitHalo(
        PoseStack pose,
        SubmitNodeCollector collector,
        float r,
        float g,
        float b,
        int iterations,
        float baseScale,
        float scaleRange,
        float baseAlpha,
        float alphaRange
    ) {
        collector.submitCustomGeometry(
            pose,
            ModRenderTypes.CELESTIAL_ATMOSPHERE,
            (last, consumer) -> {
                PoseStack haloPose = poseOf(last);
                for (int i = 0; i < iterations; i++) {
                    float progress = (float) i / iterations;
                    float scale = baseScale + progress * scaleRange;
                    float alpha = (baseAlpha - alphaRange * progress) / iterations;
                    haloPose.pushPose();
                    haloPose.translate(0.5, 0.5, 0.5);
                    haloPose.scale(scale, scale, scale);
                    haloPose.translate(-0.5, -0.5, -0.5);
                    CelestialBodyRenderer.renderColorCube(
                        haloPose.last(),
                        consumer,
                        r,
                        g,
                        b,
                        alpha,
                        LightCoordsUtil.FULL_BRIGHT,
                        OverlayTexture.NO_OVERLAY
                    );
                    haloPose.popPose();
                }
            }
        );
    }

    /// 将当前姿态包装为单层姿态栈，以适配天体渲染工具的参数形式。
    private static PoseStack poseOf(PoseStack.Pose last) {
        PoseStack ps = new PoseStack();
        ps.last().set(last);
        return ps;
    }

    // ==================== 超新星闪光与放射光束 ====================

    @SuppressWarnings("UnnecessaryLocalVariable")
    private void submitSupernovaFlash(CFARenderState state, PoseStack pose, SubmitNodeCollector collector) {
        float radius = state.getSupernovaFlashRadius();
        float alpha = state.getSupernovaFlashAlpha();
        Identifier tex = state.getSupernovaFrameTexture();
        double localCenterY = state.getSupernovaLocalCenterY();
        var profile = state.getSupernovaProfile();
        float t = state.getSupernovaProgress();
        if (tex == null || radius < 0.01f || alpha <= 0.01f) return;

        pose.pushPose();
        pose.translate(0.5, localCenterY, 0.5);
        int color = profile == null ? 0xFFFFFF : profile.color(t);
        collector.submitCustomGeometry(
            pose, ModRenderTypes.SUPERNOVA_FLASH.apply(tex),
            (last, consumer) -> emitFlatQuad(
                consumer, last, radius,
                ((color >> 16) & 0xFF) / 255.0f, ((color >> 8) & 0xFF) / 255.0f, (color & 0xFF) / 255.0f,
                alpha, LightCoordsUtil.FULL_BRIGHT
            )
        );
        pose.popPose();

        // 绘制类似末影龙死亡效果的向外放射光束。
        float grow = (float) Math.sqrt(t);
        float scale = state.getSupernovaScale();
        int rayCount = profile == null ? SUPERNOVA_RAY_COUNT : Math.min(SUPERNOVA_RAY_COUNT, profile.rayCount());
        float configuredLength = profile == null ? SUPERNOVA_RAY_LENGTH : Math.max(1.0f, profile.rayLength());
        float length = configuredLength * grow * scale;
        float intensity = t > 0.6f ? (1.0f - (t - 0.6f) / 0.4f) : 1.0f;
        if (length < 0.01f || intensity <= 0.01f) return;

        pose.pushPose();
        pose.translate(0.5, localCenterY, 0.5);
        long seed = state.getSupernovaSeed();
        float baseWidth = 0.25f * scale;
        float rayLen = length;
        float rayIntensity = intensity;
        float asymmetry = profile == null ? 0.0f : profile.asymmetry();
        int rayColor = profile == null ? 0xB8E8FF : profile.color(t);
        float rayR = ((rayColor >> 16) & 0xFF) / 255.0f;
        float rayG = ((rayColor >> 8) & 0xFF) / 255.0f;
        float rayB = (rayColor & 0xFF) / 255.0f;
        collector.submitCustomGeometry(
            pose, ModRenderTypes.STELLAR_BEAM, (last, consumer) -> {
                Matrix4f matrix = last.pose();
                RandomSource rand = this.supernovaRandom;
                rand.setSeed(seed);
                for (int i = 0; i < rayCount; i++) {
                    float u = rand.nextFloat() * 2.0f - 1.0f;
                    float theta = rand.nextFloat() * (float) (Math.PI * 2.0);
                    float s = (float) Math.sqrt(1.0f - u * u);
                    float dx = s * (float) Math.cos(theta);
                    float dy = u;
                    float dz = s * (float) Math.sin(theta);
                    float len = rayLen * (1.0f - asymmetry * 0.3f + (0.6f + asymmetry * 0.6f) * rand.nextFloat());
                    float rayI = rayIntensity * (0.5f + 0.5f * rand.nextFloat());
                    emitRay(
                        consumer, matrix, dx, dy, dz, len, baseWidth,
                        rayR * rayI, rayG * rayI, rayB * rayI
                    );
                }
            }
        );
        pose.popPose();
    }

    /// 从原点沿指定方向绘制尖端收束的细四棱锥光束。
    private static void emitRay(
        VertexConsumer consumer,
        Matrix4f matrix,
        float dx,
        float dy,
        float dz,
        float length,
        float halfWidth,
        float r,
        float g,
        float b
    ) {
        float inverseLength = Mth.invSqrt(dx * dx + dy * dy + dz * dz);
        dx *= inverseLength;
        dy *= inverseLength;
        dz *= inverseLength;

        float n1x = Math.abs(dy) > 0.99f ? 0.0f : -dz;
        float n1y = Math.abs(dy) > 0.99f ? dz : 0.0f;
        float n1z = Math.abs(dy) > 0.99f ? -dy : dx;
        float n1Scale = halfWidth * Mth.invSqrt(n1x * n1x + n1y * n1y + n1z * n1z);
        n1x *= n1Scale;
        n1y *= n1Scale;
        n1z *= n1Scale;

        float n2x = dy * n1z - dz * n1y;
        float n2y = dz * n1x - dx * n1z;
        float n2z = dx * n1y - dy * n1x;
        float n2Scale = halfWidth * Mth.invSqrt(n2x * n2x + n2y * n2y + n2z * n2z);
        n2x *= n2Scale;
        n2y *= n2Scale;
        n2z *= n2Scale;

        float tipX = dx * length;
        float tipY = dy * length;
        float tipZ = dz * length;
        float c0x = -n1x - n2x;
        float c0y = -n1y - n2y;
        float c0z = -n1z - n2z;
        float c1x = n1x - n2x;
        float c1y = n1y - n2y;
        float c1z = n1z - n2z;
        float c2x = n1x + n2x;
        float c2y = n1y + n2y;
        float c2z = n1z + n2z;
        float c3x = -n1x + n2x;
        float c3y = -n1y + n2y;
        float c3z = -n1z + n2z;
        emitRaySide(consumer, matrix, c0x, c0y, c0z, c1x, c1y, c1z, tipX, tipY, tipZ, r, g, b);
        emitRaySide(consumer, matrix, c1x, c1y, c1z, c2x, c2y, c2z, tipX, tipY, tipZ, r, g, b);
        emitRaySide(consumer, matrix, c2x, c2y, c2z, c3x, c3y, c3z, tipX, tipY, tipZ, r, g, b);
        emitRaySide(consumer, matrix, c3x, c3y, c3z, c0x, c0y, c0z, tipX, tipY, tipZ, r, g, b);
    }

    private static void emitRaySide(
        VertexConsumer consumer,
        Matrix4f matrix,
        float x0,
        float y0,
        float z0,
        float x1,
        float y1,
        float z1,
        float tipX,
        float tipY,
        float tipZ,
        float r,
        float g,
        float b
    ) {
        beamVertex(consumer, matrix, x0, y0, z0, r, g, b, 1.0f);
        beamVertex(consumer, matrix, x1, y1, z1, r, g, b, 1.0f);
        beamVertex(consumer, matrix, tipX, tipY, tipZ, 0f, 0f, 0f, 1.0f);
        beamVertex(consumer, matrix, tipX, tipY, tipZ, 0f, 0f, 0f, 1.0f);
    }

    @SuppressWarnings("SameParameterValue")
    private static void beamVertex(
        VertexConsumer consumer,
        Matrix4f matrix,
        float x,
        float y,
        float z,
        float r,
        float g,
        float b,
        float a
    ) {
        consumer.addVertex(matrix, x, y, z).setColor(r, g, b, a);
    }

    /// 在 XZ 平面绘制以原点为中心、边长为两倍半径且法线向上的水平四边形。
    @SuppressWarnings("SameParameterValue")
    private static void emitFlatQuad(
        VertexConsumer vc,
        PoseStack.Pose pose,
        float r,
        float red,
        float green,
        float blue,
        float alpha,
        int light
    ) {
        int overlay = OverlayTexture.NO_OVERLAY;
        vc.addVertex(pose, -r, 0f, -r)
            .setColor(red, green, blue, alpha)
            .setUv(0f, 0f)
            .setOverlay(overlay)
            .setLight(light)
            .setNormal(pose, 0f, 1f, 0f);
        vc.addVertex(pose, -r, 0f, r)
            .setColor(red, green, blue, alpha)
            .setUv(0f, 1f)
            .setOverlay(overlay)
            .setLight(light)
            .setNormal(pose, 0f, 1f, 0f);
        vc.addVertex(pose, r, 0f, r)
            .setColor(red, green, blue, alpha)
            .setUv(1f, 1f)
            .setOverlay(overlay)
            .setLight(light)
            .setNormal(pose, 0f, 1f, 0f);
        vc.addVertex(pose, r, 0f, -r)
            .setColor(red, green, blue, alpha)
            .setUv(1f, 0f)
            .setOverlay(overlay)
            .setLight(light)
            .setNormal(pose, 0f, 1f, 0f);
    }

    // ==================== 托举光束 ====================

    /**
     * 在天气与云层完成后渲染本帧收集的锻星砧托举光束。
     */
    public static boolean hasDeferredTractorBeams() {
        return !DEFERRED_TRACTOR_BEAMS.isEmpty();
    }

    public static void renderDeferredTractorBeams(
        PoseStack pose,
        SubmitNodeCollector collector,
        Vec3 cameraPosition
    ) {
        if (DEFERRED_TRACTOR_BEAMS.isEmpty()) return;
        for (TractorBeamData data : DEFERRED_TRACTOR_BEAMS.values()) {
            pose.pushPose();
            pose.translate(
                data.pos().getX() - cameraPosition.x(),
                data.pos().getY() - cameraPosition.y(),
                data.pos().getZ() - cameraPosition.z()
            );
            final float beamHeight = data.beamHeight();
            final float animProgress = data.animationProgress();
            collector.submitCustomGeometry(
                pose,
                ModRenderTypes.STELLAR_BEAM,
                (matrix, consumer) -> emitTractorBeam(consumer, matrix.pose(), beamHeight, animProgress)
            );
            if (data.neutron() != null) {
                data.neutron().submit(pose, collector);
            }
            pose.popPose();
        }
        DEFERRED_TRACTOR_BEAMS.clear();
    }

    private static void emitTractorBeam(
        VertexConsumer consumer,
        Matrix4f matrix,
        float beamHeight,
        float animProgress
    ) {
        float apexY = BEAM_BASE_Y + beamHeight;
        for (int layer = BEAM_GLOW_LAYERS; layer >= 1; layer--) {
            float half = BEAM_INNER_HALF + BEAM_GLOW_HALF_STEP * layer;
            float falloff = 1.0f / (layer + 1);
            falloff *= falloff * 2.0f;
            float r = 0.045f * falloff * animProgress;
            float g = 0.10f * falloff * animProgress;
            float b = 0.13f * falloff * animProgress;
            emitBeamPyramid(consumer, matrix, half, apexY, r, g, b, 0.12f);
        }
        emitBeamPyramid(
            consumer, matrix, BEAM_INNER_HALF, apexY,
            0.11f * animProgress, 0.20f * animProgress, 0.23f * animProgress, 0.22f
        );
    }

    /// 发射一个以 (0.5,0.5) 为水平中心的四棱锥：方形底面在 BEAM_BASE_Y、半宽 halfWidth，锥尖在 (0.5, apexY, 0.5)。
    private static void emitBeamPyramid(
        VertexConsumer vc,
        Matrix4f matrix,
        float halfWidth,
        float apexY,
        float r,
        float g,
        float b,
        float apexFade
    ) {
        float cx = 0.5f;
        float cz = 0.5f;
        float x0 = cx - halfWidth;
        float x1 = cx + halfWidth;
        float z0 = cz - halfWidth;
        float z1 = cz + halfWidth;
        float ar = r * apexFade;
        float ag = g * apexFade;
        float ab = b * apexFade;
        emitBeamSide(vc, matrix, x0, z0, x1, z0, cx, apexY, cz, r, g, b, ar, ag, ab);
        emitBeamSide(vc, matrix, x1, z0, x1, z1, cx, apexY, cz, r, g, b, ar, ag, ab);
        emitBeamSide(vc, matrix, x1, z1, x0, z1, cx, apexY, cz, r, g, b, ar, ag, ab);
        emitBeamSide(vc, matrix, x0, z1, x0, z0, cx, apexY, cz, r, g, b, ar, ag, ab);
    }

    private static void emitBeamSide(
        VertexConsumer consumer,
        Matrix4f matrix,
        float x0,
        float z0,
        float x1,
        float z1,
        float apexX,
        float apexY,
        float apexZ,
        float r,
        float g,
        float b,
        float apexR,
        float apexG,
        float apexB
    ) {
        beamVertex(consumer, matrix, x0, BEAM_BASE_Y, z0, r, g, b, 1.0f);
        beamVertex(consumer, matrix, x1, BEAM_BASE_Y, z1, r, g, b, 1.0f);
        beamVertex(consumer, matrix, apexX, apexY, apexZ, apexR, apexG, apexB, 1.0f);
        beamVertex(consumer, matrix, apexX, apexY, apexZ, apexR, apexG, apexB, 1.0f);
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 512;
    }

    @Override
    public AABB getRenderBoundingBox(CelestialForgingAnvilBlockEntity be) {
        BlockState state = be.getBlockState();
        CelestialBodyData body = be.getCelestialBodyData();
        float centerY = CelestialBodyData.dynamicCenterY(body, be.isAmplify());
        float fullBodyScale = body == null ? 6.0F : body.bodyScale() * CelestialBodyData.BODY_SCALE_FACTOR;
        var visual = body instanceof StarData ? be.getStellarVisualState(1) : null;
        if (visual != null && be.getEvolutionTrack() != null && be.getStellarEvolutionState() != null) {
            float structural = be.getStellarStructuralBodyScale(1);
            fullBodyScale = structural * CelestialBodyData.BODY_SCALE_FACTOR;
            centerY = CelestialBodyData.centerYForVisualBodyScale(structural, be.isAmplify());
            if (visual.ejectaRadius() > visual.radius()) {
                fullBodyScale *= visual.ejectaRadius() / Math.max(visual.radius(), 0.01F);
            }
        }
        float bodyReach = body instanceof StarData ? fullBodyScale * StellarRadiance.MAX_HALO_SCALE : fullBodyScale;
        if (visual != null) {
            bodyReach = Math.max(
                bodyReach,
                fullBodyScale * Math.max(1 + visual.pulsationAmplitude(), 1.55F + visual.windStrength())
            );
            var event = be.getStellarEventProfile();
            if (event != null) {
                bodyReach = Math.max(
                    bodyReach,
                    fullBodyScale * Math.max(1, Math.max(event.maxCoreRadius(), event.maxEjectaRadius()))
                );
            }
        }
        if (body instanceof SpecialCelestialBodyData special && special.isEasterEgg()) {
            bodyReach *= EASTER_EGG_SCALE;
        }
        float ringReach = visual == null ? CelestialBodyData.ringSystemScale(body, be.isAmplify())
            : CelestialBodyData.ringSystemScaleForVisualBodyScale(be.getStellarStructuralBodyScale(1));
        float reach = Math.max(Math.max(bodyReach, ringReach), be.getSmoothRingScale());
        reach = Math.max(
            reach,
            be.getSmoothBodyScale() * (body instanceof StarData ? StellarRadiance.MAX_HALO_SCALE : 1)
        );
        float maxHeight = Math.max(centerY + reach * 1.5F, be.isAmplify() ? 18.0F : 12.0F);
        float maxHorizontal = Math.max(be.isAmplify() ? 3 : 1, reach * 1.5F);
        if (be.getSupernovaFlashTicks() > 0) {
            float explosionScale = Math.max(1.0f, be.getSupernovaScale());
            var profile = be.getMegastructureManager().getAcceleratorHandler().getEventProfile(be.getSupernovaProfileId());
            float profileRayLength = profile == null ? SUPERNOVA_RAY_LENGTH : profile.rayLength();
            float flashReach = Math.max(SUPERNOVA_MAX_RADIUS, profileRayLength) * explosionScale * 1.5f + 2;
            double cy = be.getSupernovaCenterY();
            return new AABB(
                be.getBlockPos().getX() + 0.5, cy, be.getBlockPos().getZ() + 0.5,
                be.getBlockPos().getX() + 0.5, cy, be.getBlockPos().getZ() + 0.5
            ).inflate(flashReach);
        }
        AABB aabb = new AABB(be.getBlockPos().offset(state.getValue(CelestialForgingAnvilBlock.HALF).getOffset()))
            .inflate(maxHorizontal, reach * 1.5F, maxHorizontal);
        return aabb.setMaxY(aabb.maxY + maxHeight);
    }

    private static float maxRingLayerRadius(CelestialForgingAnvilBlockEntity be, float partialTicks) {
        CelestialBodyData body = be.getCelestialBodyData();
        CelestialBodyData previous = be.getAnimationPreviousBodyData();
        CelestialBodyData effective = be.getEffectiveBodyDataForRendering();
        boolean amplified = be.isAmplify();
        CelestialRefactorOption option = be.getActiveMegastructureOption();
        boolean brownDyson = option != null && ModMegastructures.DYSON_SPHERE_BROWN_DWARF.get() == option.definition();
        boolean smallDyson = option != null && ModMegastructures.DYSON_SPHERE_SMALL.get() == option.definition();
        boolean largeDyson = option != null && ModMegastructures.DYSON_SPHERE_LARGE.get() == option.definition();
        boolean penrose = option != null && ModMegastructures.PENROSE_SPHERE.get() == option.definition();
        boolean coil = option != null && ModMegastructures.MAGNETAR_COIL.get() == option.definition();
        boolean decompressor = option != null && ModMegastructures.MATTER_DECOMPRESSOR.get() == option.definition();

        boolean small = body != null && !body.usesLargeStellarRings();
        float progress = be.getAnimationProgress(partialTicks);
        float radius = 0;
        if (!(effective instanceof SpecialCelestialBodyData special && special.isEasterEgg())) {
            for (int layer = 1; layer <= 3; layer++) {
                boolean present = amplified ? switch (layer) {
                    case 1 -> !smallDyson && !penrose && !coil && !decompressor;
                    case 2 -> !smallDyson && !largeDyson && !(penrose && small && !be.isAcceleratorActive());
                    default -> !smallDyson && !largeDyson && !(penrose && !be.isAcceleratorActive());
                } : layer == 1 || !brownDyson;
                if (!present) continue;
                int ring = amplified ? layer + 3 : layer;
                boolean visible = isRingVisible(ring, body, amplified);
                boolean wasVisible = previous == null || isRingVisible(ring, previous, amplified);
                float scale;
                if (be.getAnimationTicks() <= 0) {
                    scale = visible ? 1 : 0;
                } else {
                    if (visible && wasVisible) {
                        scale = 1;
                    } else {
                        if (visible) {
                            scale = be.isAnimationForward() ? progress : 1 - progress;
                        } else {
                            if (wasVisible) {
                                scale = be.isAnimationForward() ? 1 - progress : progress;
                            } else {
                                scale = 0;
                            }
                        }
                    }
                }
                if (scale > 0.01f) radius = Math.max(radius, ringRadius(ring) * be.getSmoothRingScale() * scale);
            }
        }
        if (!amplified && brownDyson && body != null && progress >= 0.001f) {
            float sphereScale = 6 + (CelestialBodyData.ringSystemScale(
                body,
                false
            ) - 6) * (be.getRedstoneSignal() / 15.0f);
            radius = Math.max(radius, ringRadius(2) * sphereScale);
            radius = Math.max(radius, ringRadius(3) * be.getSmoothRingScale());
        } else {
            if (amplified && body instanceof StarData) {
                int ring = largeDyson ? 5 : (smallDyson || penrose || coil || decompressor ? 4 : 0);
                if (smallDyson && small) ring = 5;
                if (largeDyson && !small) ring = 6;
                if (ring != 0) radius = Math.max(radius, ringRadius(ring) * be.getSmoothRingScale());
            }
        }
        return radius;
    }

    public AABB getOcclusionBoundingBox(CelestialForgingAnvilBlockEntity be, float partialTicks) {
        BlockPos pos = be.getBlockPos();
        CelestialBodyData body = be.getEffectiveBodyDataForRendering();
        double x = pos.getX() + 0.5;
        double z = pos.getZ() + 0.5;
        double y = pos.getY() + be.getSmoothCenterY();
        float progress = be.getAnimationProgress(partialTicks);
        boolean canRender = body != null && (!body.requiresAmplifier() || be.isAmplifierPresent());
        float half = maxRingLayerRadius(be, partialTicks);
        if (canRender) {
            float scale = be.getSmoothBodyScale() * progress;
            float bodyScale = scale;
            if (body instanceof SpecialCelestialBodyData special) {
                if (special.isEasterEgg()) {
                    bodyScale *= EASTER_EGG_SCALE;
                } else {
                    if (special.isErrorPlanet()) {
                        bodyScale *= 0.25f;
                    }
                }
            }
            if (bodyScale >= 0.001f) half = Math.max(half, bodyRadiusFactor(be, body, partialTicks) * bodyScale);
            if (body.ringType() != RingType.NONE) {
                float multiplier = body instanceof RockyPlanetData ? 1.35f : (body instanceof GiantPlanetData ? 1.3f : 1.4f);
                float ringScale = scale * multiplier;
                if (ringScale >= 0.001f) {
                    half = Math.max(half, ringScale);
                }
            }
        }
        AABB bounds = new AABB(x - half, y - half, z - half, x + half, y + half, z + half);
        if (canRender && be.getSmoothBeamHeight() > 0.01f && progress > 0.01f) {
            float beamHalf = BEAM_INNER_HALF + BEAM_GLOW_HALF_STEP * BEAM_GLOW_LAYERS;
            double baseY = pos.getY() + BEAM_BASE_Y;
            bounds = bounds.minmax(new AABB(
                x - beamHalf, baseY, z - beamHalf,
                x + beamHalf, baseY + be.getSmoothBeamHeight(), z + beamHalf
            ));
        }
        return supernovaBounds(be, partialTicks, bounds);
    }

    private static AABB supernovaBounds(CelestialForgingAnvilBlockEntity be, float partialTicks, AABB bounds) {
        int ticks = be.getSupernovaFlashTicks();
        if (ticks <= 0) {
            return bounds;
        }

        int total = CelestialForgingAnvilBlockEntity.SUPERNOVA_FLASH_TICKS;
        float t = Math.clamp((total - ticks + partialTicks) / total, 0.0f, 1.0f);
        float scale = be.getSupernovaScale() <= 0 ? 1 : be.getSupernovaScale();
        var profile = be.getMegastructureManager().getAcceleratorHandler().getEventProfile(be.getSupernovaProfileId());
        float grow = Mth.sqrt(t);

        float radius = (profile == null ? SUPERNOVA_MAX_RADIUS : Math.max(
            2,
            profile.rayLength() * 0.65f
        )) * grow * scale;

        float alpha = t > 0.75f ? 1 - (t - 0.75f) / 0.25f : 1;
        if (radius < 0.01f || alpha <= 0.01f) {
            return bounds;
        }

        double x = be.getBlockPos().getX() + 0.5;
        double y = be.getSupernovaCenterY();
        double z = be.getBlockPos().getZ() + 0.5;

        bounds = bounds.minmax(new AABB(x - radius, y, z - radius, x + radius, y, z + radius));

        float length = (profile == null ? SUPERNOVA_RAY_LENGTH : Math.max(1, profile.rayLength())) * grow * scale;
        float intensity = t > 0.6f ? 1 - (t - 0.6f) / 0.4f : 1;
        if (length < 0.01f || intensity <= 0.01f) {
            return bounds;
        }

        long seed = be.getSupernovaEventSeed();
        if (seed == 0) {
            seed = be.getBlockPos().asLong() ^ 0x5DEECE66DL;
        }

        RandomSource random = RandomSource.create(seed);

        int count = profile == null ? SUPERNOVA_RAY_COUNT : Math.min(SUPERNOVA_RAY_COUNT, profile.rayCount());
        float asymmetry = profile == null ? 0 : profile.asymmetry();
        float reach = (float) Math.sqrt(2) * 0.25f * scale;
        for (int ray = 0; ray < count; ray++) {
            random.nextFloat();
            random.nextFloat();
            float rayLength = length * (1 - asymmetry * 0.3f + (0.6f + asymmetry * 0.6f) * random.nextFloat());
            random.nextFloat();
            reach = Math.max(reach, rayLength);
        }
        if (count > 0) {
            bounds = bounds.minmax(new AABB(
                x - reach,
                y - reach,
                z - reach,
                x + reach,
                y + reach,
                z + reach
            ));
        }
        return bounds;
    }
}

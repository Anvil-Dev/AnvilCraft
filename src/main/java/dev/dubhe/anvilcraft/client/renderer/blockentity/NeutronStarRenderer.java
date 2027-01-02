package dev.dubhe.anvilcraft.client.renderer.blockentity;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.dubhe.anvilcraft.block.entity.celestial.StarData;
import dev.dubhe.anvilcraft.integration.iris.CelestialIrisRenderer;
import dev.dubhe.anvilcraft.integration.iris.IrisState;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** 在星核自转坐标系内绘制双极光柱、扫过的光幕和沿磁场流动的辉光。 */
record NeutronStarRenderer(
    float centerY, float scale, float axialTilt, float rotationDegrees, int speedLevel, float tilt, float fieldPhase
) {
    // 光幕和磁感线靠顶点透明度消隐，使用源透明度加色，避免无权重的加色把边缘也叠亮。
    static final RenderType BEAM = RenderType.create(
        "anvilcraft:neutron_star_beam", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 32768, false, false,
        RenderType.CompositeState.builder()
            .setShaderState(RenderStateShard.POSITION_COLOR_SHADER)
            .setTransparencyState(RenderStateShard.LIGHTNING_TRANSPARENCY)
            .setCullState(RenderStateShard.NO_CULL)
            .setDepthTestState(RenderStateShard.LEQUAL_DEPTH_TEST)
            .setWriteMaskState(RenderStateShard.COLOR_WRITE)
            .createCompositeState(false)
    );
    private static final float JET_LENGTH = 24f / 16;
    private static final float JET_HALF_WIDTH = 1f / 16;
    private static final float GLOW_WIDTH = 0.17f;
    static final float JET_BOUNDS = (float) Math.hypot(JET_LENGTH, GLOW_WIDTH);
    private static final int JET_SEGMENTS = 18;
    private static final int FIELD_SEGMENTS = 28;
    private static final int ARC_SEGMENTS = 12;
    private static final int FLARE_SEGMENTS = 16;

    NeutronStarRenderer(StarData star, float centerY, float scale, double ticks) {
        this(
            centerY, scale, star.axialTilt() * Mth.DEG_TO_RAD,
            // 光柱每自转两圈扫过三圈，按两圈取余可保持跨周连续。
            (float) (ticks * degreesPerTick(star.rotationSpeed()) % 720), Math.clamp(star.rotationSpeed(), 0, 5),
            (star.magneticFieldStrength() >= 5 ? 15 : 10) * Mth.DEG_TO_RAD, (float) (ticks % 24 / 24)
        );
    }

    private static int degreesPerTick(int level) {
        return 60 + 8 * Math.clamp(level, 0, 5);
    }

    void submit(PoseStack pose, MultiBufferSource buffers) {
        // 光影合成先写入恒星表面深度，再在透明层绘制光柱。
        if (IrisState.isShaderEnabled() && CelestialIrisRenderer.deferAtmosphere(pose, this::render)) {
            return;
        }
        this.render(pose, buffers);
    }

    void render(PoseStack pose, MultiBufferSource buffers) {
        VertexConsumer vertices = buffers.getBuffer(BEAM);
        float rotation = this.rotationDegrees * Mth.DEG_TO_RAD;
        Matrix4f matrix = new Matrix4f(pose.last().pose()).translate(0.5f, this.centerY, 0.5f)
            .scale(this.scale).rotateX(this.axialTilt).rotateY(rotation);
        float sweep = (80 + 6 * this.speedLevel) * Mth.DEG_TO_RAD;
        arc(vertices, matrix, 0, 0.12f, 0.32f, sweep * 0.75f);
        arc(vertices, matrix, 2.1f, -0.02f, 0.35f, sweep);
        arc(vertices, matrix, 4.6f, -0.14f, 0.31f, sweep * 0.55f);
        Matrix4f axis = matrix.rotateY(rotation * 0.5f);
        this.jetTrails(vertices, axis, sweep);
        axis.rotateX(this.tilt);
        Vector3f camera = new Matrix4f(axis).invert().transformPosition(new Vector3f());
        // 取磁轴两侧的轮廓，避免多条背面的磁感线叠在星核和光柱上。
        axis.rotateY((float) Math.atan2(camera.x, camera.z));
        float alignment = camera.y * camera.y / Math.max(1e-8f, camera.lengthSquared());
        float pulse = alignment * alignment;
        pulse *= pulse;
        for (int side = -1; side <= 1; side += 2) {
            this.magneticField(vertices, axis, side, 1 - alignment);
            beam(vertices, axis, side, pulse);
            flare(vertices, axis, side, camera, pulse);
        }
    }

    private void magneticField(VertexConsumer vertices, Matrix4f axis, int side, float visibility) {
        final Vector3f point = new Vector3f();
        final Vector3f offset = new Vector3f();
        final Vector3f previous = new Vector3f();
        final Vector3f previousOffset = new Vector3f();
        for (int layer = 0; layer < 3; layer++) {
            float radius = 0.59f + 0.18f * layer;
            float phase = this.fieldPhase + layer * 0.14f;
            float previousAlpha = 0;
            for (int i = 0; i <= FIELD_SEGMENTS; i++) {
                float t = i / (float) FIELD_SEGMENTS;
                float theta = Mth.PI * (0.125f + 0.75f * t);
                float sin = Mth.sin(theta);
                float cos = Mth.cos(theta);
                // 偶极曲线向两极拉长，外侧逐渐消隐，只让流光沿曲线从一极移向另一极。
                float wave = 0.5f + 0.5f * Mth.cos(Mth.TWO_PI * (t - phase));
                wave *= wave;
                wave *= wave;
                float alpha = (0.26f + 0.62f * wave) * (0.61f + 0.5f * cos * cos) * (1 - layer * 0.15f) * visibility;
                point.set(side * sin, 1.55f * cos, 0).mul(radius * sin * sin);
                offset.set(1.55f * (3 * cos * cos - 1), -side * 3 * sin * cos, 0).normalize(0.014f + 0.01f * wave);
                if (i > 0) {
                    for (int edge = -1; edge <= 1; edge += 2) {
                        vertices.addVertex(axis, previous.x, previous.y, 0).setColor(0.5f, 0.9f, 1f, previousAlpha);
                        fieldEdge(vertices, axis, previous, previousOffset, edge);
                        fieldEdge(vertices, axis, point, offset, edge);
                        vertices.addVertex(axis, point.x, point.y, 0).setColor(0.5f, 0.9f, 1f, alpha);
                    }
                }
                previous.set(point);
                previousOffset.set(offset);
                previousAlpha = alpha;
            }
        }
    }

    private static void fieldEdge(VertexConsumer vertices, Matrix4f axis, Vector3f point, Vector3f offset, int edge) {
        vertices.addVertex(axis, point.x + edge * offset.x, point.y + edge * offset.y, 0).setColor(0.18f, 0.55f, 1f, 0f);
    }

    private static void arc(VertexConsumer vertices, Matrix4f matrix, float start, float height, float radius, float sweep) {
        for (int i = 0; i < ARC_SEGMENTS; i++) {
            float a = i / (float) ARC_SEGMENTS;
            float b = (i + 1) / (float) ARC_SEGMENTS;
            arcEdge(vertices, matrix, start - a * sweep, height, radius, 1 - a, 1);
            arcEdge(vertices, matrix, start - b * sweep, height, radius, 1 - b, -1);
        }
    }

    private static void arcEdge(VertexConsumer vertices, Matrix4f matrix, float angle, float height, float radius, float fade, int side) {
        float x = Mth.sin(angle);
        float z = Mth.cos(angle);
        // 截面同时向外和向上倾斜，让俯视和侧视都能看到流光。
        float width = 0.022f * fade * side;
        vertices.addVertex(matrix, x * (radius - width), height - width, z * (radius - width))
            .setColor(0.36f, 0.85f, 1f, 0.95f * fade);
        vertices.addVertex(matrix, x * (radius + width), height + width, z * (radius + width))
            .setColor(0.36f, 0.85f, 1f, 0.95f * fade);
    }

    private static void beam(VertexConsumer vertices, Matrix4f axis, int pole, float pulse) {
        // 光柱与拖影使用同一加色通道，避免普通透明模型覆盖发光的中线。
        float root = pole * 0.16f;
        float mid = pole * JET_LENGTH * 0.8f;
        float end = pole * JET_LENGTH;
        float intensity = 0.86f + 0.14f * pulse;
        for (int side = -1; side <= 1; side += 2) {
            float edge = side * JET_HALF_WIDTH;
            float halo = side * GLOW_WIDTH;
            vertices.addVertex(axis, 0, root, 0).setColor(1f, 1f, 1f, 1f);
            vertices.addVertex(axis, edge, root, 0).setColor(0.6f, 0.92f, 1f, intensity);
            vertices.addVertex(axis, edge, mid, 0).setColor(0.3f, 0.65f, 1f, 0.62f);
            vertices.addVertex(axis, 0, mid, 0).setColor(0.94f, 1f, 1f, intensity);

            vertices.addVertex(axis, 0, mid, 0).setColor(0.94f, 1f, 1f, intensity);
            vertices.addVertex(axis, edge, mid, 0).setColor(0.3f, 0.65f, 1f, 0.62f);
            vertices.addVertex(axis, edge, end, 0).setColor(0.2f, 0.45f, 1f, 0f);
            vertices.addVertex(axis, 0, end, 0).setColor(0.55f, 0.85f, 1f, 0f);

            vertices.addVertex(axis, 0, root, 0).setColor(0.52f, 0.85f, 1f, 0.75f);
            vertices.addVertex(axis, halo, root, 0).setColor(0.15f, 0.48f, 1f, 0f);
            vertices.addVertex(axis, halo, end, 0).setColor(0.15f, 0.35f, 1f, 0f);
            vertices.addVertex(axis, 0, end, 0).setColor(0.2f, 0.5f, 1f, 0f);
        }
    }

    private static void flare(VertexConsumer vertices, Matrix4f axis, int pole, Vector3f camera, float pulse) {
        float center = pole * 0.25f;
        float pitch = (float) Math.atan2(camera.y - center, Math.hypot(camera.x, camera.z));
        final float transverse = Mth.cos(pitch);
        final float alignment = Mth.sin(pitch);
        float radius = 0.16f + 0.09f * pulse;
        float x = radius;
        float y = 0;
        float intensity = 0.74f + 0.26f * pulse;
        for (int i = 1; i <= FLARE_SEGMENTS; i++) {
            float angle = Mth.TWO_PI * i / FLARE_SEGMENTS;
            vertices.addVertex(axis, 0, center, 0).setColor(1f, 0.96f, 1f, intensity);
            vertices.addVertex(axis, x, center + y * transverse, -y * alignment).setColor(0.35f, 0.45f, 1f, 0f);
            x = radius * Mth.cos(angle);
            y = radius * Mth.sin(angle);
            vertices.addVertex(axis, x, center + y * transverse, -y * alignment).setColor(0.35f, 0.45f, 1f, 0f);
            vertices.addVertex(axis, 0, center, 0).setColor(1f, 0.96f, 1f, intensity);
        }
    }

    private void jetTrails(VertexConsumer vertices, Matrix4f matrix, float sweep) {
        boolean fast = this.speedLevel >= 4;
        // 高速光柱每刻扫过星核转角的 1.5 倍，保留 1.2 刻的余辉，填补相邻帧之间的空隙。
        float span = fast ? degreesPerTick(this.speedLevel) * 1.5f * 1.2f * Mth.DEG_TO_RAD : sweep;
        int segments = fast ? 30 : JET_SEGMENTS;
        float radial = Mth.sin(this.tilt);
        float y = Mth.cos(this.tilt);
        float x0 = 0;
        float z0 = radial;
        float alpha0 = 1;
        float length0 = JET_LENGTH;
        float boost = fast ? (this.speedLevel - 3) * 0.5f : 0;
        float brightness = 0.46f + 0.38f * boost;
        for (int i = 1; i <= segments; i++) {
            float age = i / (float) segments;
            float azimuth = -age * span;
            float x1 = radial * Mth.sin(azimuth);
            float z1 = radial * Mth.cos(azimuth);
            float remaining = 1 - age * age;
            float alpha1 = (1 - age + boost * 0.8f * age * (1 - age)) * remaining;
            float length1 = JET_LENGTH * (1 - 0.075f * age);
            for (int pole = -1; pole <= 1; pole += 2) {
                float tip0 = pole * length0;
                float tip1 = pole * length1;
                float mid0 = tip0 * 0.8f;
                float mid1 = tip1 * 0.8f;
                float root = pole * 0.1875f;
                vertices.addVertex(matrix, x0 * root, y * root, z0 * root).setColor(0.53f, 0.9f, 1f, 0.65f * alpha0);
                vertices.addVertex(matrix, x0 * mid0, y * mid0, z0 * mid0).setColor(0.32f, 0.52f, 1f, brightness * alpha0);
                vertices.addVertex(matrix, x1 * mid1, y * mid1, z1 * mid1).setColor(0.32f, 0.52f, 1f, brightness * alpha1);
                vertices.addVertex(matrix, x1 * root, y * root, z1 * root).setColor(0.53f, 0.9f, 1f, 0.65f * alpha1);

                vertices.addVertex(matrix, x0 * mid0, y * mid0, z0 * mid0).setColor(0.32f, 0.52f, 1f, brightness * alpha0);
                vertices.addVertex(matrix, x0 * tip0, y * tip0, z0 * tip0).setColor(0.5f, 0.24f, 1f, 0f);
                vertices.addVertex(matrix, x1 * tip1, y * tip1, z1 * tip1).setColor(0.5f, 0.24f, 1f, 0f);
                vertices.addVertex(matrix, x1 * mid1, y * mid1, z1 * mid1).setColor(0.32f, 0.52f, 1f, brightness * alpha1);
            }
            x0 = x1;
            z0 = z1;
            alpha0 = alpha1;
            length0 = length1;
        }
    }
}

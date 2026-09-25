package com.dannyandson.tinygates.blocks;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Captures block-local vertices during BER extract, then replays them under the
 * real render matrix via SubmitNodeCollector#submitCustomGeometry. Replaces the
 * removed MultiBufferSource path.
 */
public class CapturingVertexConsumer implements VertexConsumer {

    private final List<CachedVertex> vertices = new ArrayList<>();
    private CachedVertex current;

    public List<CachedVertex> getVertices() {
        return vertices;
    }

    @Override
    public VertexConsumer addVertex(float x, float y, float z) {
        current = new CachedVertex(x, y, z);
        vertices.add(current);
        return this;
    }

    @Override
    public VertexConsumer setColor(int r, int g, int b, int a) {
        current.r = r; current.g = g; current.b = b; current.a = a;
        return this;
    }

    @Override
    public VertexConsumer setColor(int argb) {
        return setColor((argb >> 16) & 0xFF, (argb >> 8) & 0xFF, argb & 0xFF, (argb >> 24) & 0xFF);
    }

    @Override
    public VertexConsumer setUv(float u, float v) {
        current.u = u; current.v = v;
        return this;
    }

    @Override
    public VertexConsumer setUv1(int u, int v) {
        current.overlayU = u; current.overlayV = v;
        return this;
    }

    @Override
    public VertexConsumer setUv2(int u, int v) {
        current.lightU = u; current.lightV = v;
        return this;
    }

    @Override
    public VertexConsumer setUv3(float u, float v) {
        // Sheeted decal UVs — not used for geometry capture
        return this;
    }

    @Override
    public VertexConsumer setNormal(float x, float y, float z) {
        current.nx = x; current.ny = y; current.nz = z;
        return this;
    }

    @Override
    public VertexConsumer setLineWidth(float width) {
        return this;
    }

    /** Re-emit captured vertices, applying the supplied matrix once. */
    public static void replay(VertexConsumer consumer, Matrix4f matrix, List<CachedVertex> vertices) {
        for (CachedVertex vertex : vertices) {
            consumer.addVertex(matrix, vertex.x, vertex.y, vertex.z)
                    .setColor(vertex.r, vertex.g, vertex.b, vertex.a)
                    .setUv(vertex.u, vertex.v)
                    .setUv1(vertex.overlayU, vertex.overlayV)
                    .setUv2(vertex.lightU, vertex.lightV)
                    .setNormal(vertex.nx, vertex.ny, vertex.nz);
        }
    }

    /**
     * Replay for the block-breaking crack overlay.
     **/
    public static void replayCrumbling(VertexConsumer consumer, PoseStack.Pose pose, List<CachedVertex> vertices) {
        for (int i = 0; i + 3 < vertices.size(); i += 4) {
            CachedVertex v0 = vertices.get(i), v2 = vertices.get(i + 2);
            Vector3f normal = quadNormal(v0, vertices.get(i + 1), v2);
            if (normal == null) normal = quadNormal(v0, v2, vertices.get(i + 3));
            if (normal == null) normal = new Vector3f(0, 1, 0);
            for (int j = 0; j < 4; j++) {
                CachedVertex v = vertices.get(i + j);
                consumer.addVertex(pose, v.x, v.y, v.z)
                        .setColor(-1)
                        .setUv(0, 0)
                        .setUv1(0, 10)
                        .setUv2(v.lightU, v.lightV)
                        .setNormal(pose, normal.x, normal.y, normal.z);
            }
        }
    }

    // Outward normal of a CCW front face (a->b->c), or null if the triangle is degenerate.
    private static @Nullable Vector3f quadNormal(CachedVertex a, CachedVertex b, CachedVertex c) {
        Vector3f n = new Vector3f(b.x - a.x, b.y - a.y, b.z - a.z).cross(c.x - a.x, c.y - a.y, c.z - a.z);
        return n.lengthSquared() < 1.0E-12f ? null : n.normalize();
    }

    static final class CachedVertex {
        final float x, y, z;
        int r, g, b, a;
        float u, v;
        int overlayU, overlayV;
        int lightU, lightV;
        float nx, ny, nz;

        CachedVertex(float x, float y, float z) {
            this.x = x; this.y = y; this.z = z;
        }
    }
}
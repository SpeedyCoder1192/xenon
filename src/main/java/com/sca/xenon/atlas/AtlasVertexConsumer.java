package com.sca.xenon.atlas;

import com.mojang.blaze3d.vertex.VertexConsumer;

final class AtlasVertexConsumer implements VertexConsumer {

    private final VertexConsumer delegate;
    private final XenonAtlas.Slot slot;

    AtlasVertexConsumer(VertexConsumer delegate, XenonAtlas.Slot slot) {
        this.delegate = delegate;
        this.slot = slot;
    }

    private float u(float f) {
        return slot.u0() + (slot.u1() - slot.u0()) * f;
    }

    private float v(float f) {
        return slot.v0() + (slot.v1() - slot.v0()) * f;
    }

    @Override
    public VertexConsumer addVertex(float x, float y, float z) {
        return delegate.addVertex(x, y, z);
    }

    @Override
    public VertexConsumer setColor(int r, int g, int b, int a) {
        return delegate.setColor(r, g, b, a);
    }

    @Override
    public VertexConsumer setUv(float u, float v) {
        return delegate.setUv(u(u), v(v));
    }

    @Override
    public VertexConsumer setUv1(int u, int v) {
        return delegate.setUv1(u, v);
    }

    @Override
    public VertexConsumer setUv2(int u, int v) {
        return delegate.setUv2(u, v);
    }

    @Override
    public VertexConsumer setNormal(float x, float y, float z) {
        return delegate.setNormal(x, y, z);
    }

    //? if >=1.21.11 {
    /*@Override
    public VertexConsumer setColor(int argb) {
        return delegate.setColor(argb);
    }

    @Override
    public VertexConsumer setLineWidth(float width) {
        return delegate.setLineWidth(width);
    }
    *///?}

    //? if >=26.3 {
    /*@Override
    public VertexConsumer setUv3(float u, float v) {
        // Not the skin texture's coordinates, so they pass through untransformed.
        return delegate.setUv3(u, v);
    }
    *///?}

    @Override
    public void addVertex(float x, float y, float z, int color, float u, float v,
                           int overlay, int light, float nx, float ny, float nz) {
        delegate.addVertex(x, y, z, color, u(u), v(v), overlay, light, nx, ny, nz);
    }
}

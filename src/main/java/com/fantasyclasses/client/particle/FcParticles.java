package com.fantasyclasses.client.particle;

import com.fantasyclasses.registry.ModParticles;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import org.joml.Vector3f;

/** Client side classes of the three custom particles (the server only sends their type, position and "speed"). */
public final class FcParticles {
    private static final int FULL_BRIGHT = 15728880;

    private FcParticles() {}

    public static void register(RegisterParticleProvidersEvent e) {
        e.registerSpriteSet(ModParticles.SLASH_WAVE.get(), SlashWave.Provider::new);
        e.registerSpriteSet(ModParticles.RUNE_CIRCLE.get(), RuneCircle.Provider::new);
        e.registerSpriteSet(ModParticles.SPARK.get(), Spark.Provider::new);
    }

    /** Crescent that always faces the camera; its tip is turned towards the direction given as velocity. */
    static final class SlashWave extends TextureSheetParticle {
        private final float dirX, dirY, dirZ;

        SlashWave(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet sprites) {
            super(level, x, y, z, 0.0, 0.0, 0.0);
            double len = Math.sqrt(vx * vx + vy * vy + vz * vz);
            if (len < 1.0E-6) {
                dirX = 1.0F;
                dirY = 0.0F;
                dirZ = 0.0F;
            } else {
                dirX = (float) (vx / len);
                dirY = (float) (vy / len);
                dirZ = (float) (vz / len);
            }
            this.xd = 0.0;
            this.yd = 0.0;
            this.zd = 0.0;
            this.lifetime = 7;
            this.quadSize = 1.7F;
            this.gravity = 0.0F;
            this.hasPhysics = false;
            this.rCol = 0.86F;
            this.gCol = 0.97F;
            this.bCol = 1.0F;
            this.alpha = 0.95F;
            this.pickSprite(sprites);
        }

        @Override
        public void tick() {
            super.tick();
            this.alpha = 0.95F * Math.max(0.0F, 1.0F - (float) this.age / (float) this.lifetime);
        }

        @Override
        public void render(VertexConsumer vc, Camera camera, float pt) {
            Vector3f left = camera.getLeftVector();
            Vector3f up = camera.getUpVector();
            float dl = dirX * left.x() + dirY * left.y() + dirZ * left.z();
            float du = dirX * up.x() + dirY * up.y() + dirZ * up.z();
            float ang = (float) Math.atan2(du, -dl);
            this.oRoll = ang;
            this.roll = ang;
            super.render(vc, camera, pt);
        }

        @Override
        public ParticleRenderType getRenderType() { return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT; }

        @Override
        protected int getLightColor(float pt) { return FULL_BRIGHT; }

        static final class Provider implements ParticleProvider<SimpleParticleType> {
            private final SpriteSet sprites;

            Provider(SpriteSet sprites) { this.sprites = sprites; }

            @Override
            public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z,
                                           double vx, double vy, double vz) {
                return new SlashWave(level, x, y, z, vx, vy, vz, sprites);
            }
        }
    }

    /** Magic circle lying on the ground. The colour comes in as the velocity (r, g, b = 0..1). */
    static final class RuneCircle extends TextureSheetParticle {
        private float spin;

        RuneCircle(ClientLevel level, double x, double y, double z, double r, double g, double b, SpriteSet sprites) {
            super(level, x, y, z, 0.0, 0.0, 0.0);
            this.xd = 0.0;
            this.yd = 0.0;
            this.zd = 0.0;
            this.lifetime = 26;
            this.quadSize = 1.25F;
            this.gravity = 0.0F;
            this.hasPhysics = false;
            this.rCol = clamp01(r);
            this.gCol = clamp01(g);
            this.bCol = clamp01(b);
            if (r == 0.0 && g == 0.0 && b == 0.0) {
                this.rCol = 0.7F;
                this.gCol = 0.8F;
                this.bCol = 1.0F;
            }
            this.spin = (float) (Math.random() * Math.PI * 2.0);
            this.pickSprite(sprites);
        }

        private static float clamp01(double v) { return (float) Math.max(0.0, Math.min(1.0, v)); }

        @Override
        public void tick() {
            super.tick();
            this.spin += 0.12F;
            float fadeIn = Math.min(1.0F, (this.age + 1) / 4.0F);
            float fadeOut = this.age > this.lifetime * 0.6F ? Math.max(0.0F, 1.0F - (this.age - this.lifetime * 0.6F) / (this.lifetime * 0.4F)) : 1.0F;
            this.alpha = 0.9F * fadeIn * fadeOut;
        }

        @Override
        public void render(VertexConsumer vc, Camera camera, float pt) {
            Vec3 cam = camera.getPosition();
            float cx = (float) (Mth.lerp(pt, this.xo, this.x) - cam.x());
            float cy = (float) (Mth.lerp(pt, this.yo, this.y) - cam.y());
            float cz = (float) (Mth.lerp(pt, this.zo, this.z) - cam.z());
            float s = this.getQuadSize(pt);
            float ang = this.spin + pt * 0.12F;
            float cos = Mth.cos(ang);
            float sin = Mth.sin(ang);
            float[] cxs = {-s, -s, s, s};
            float[] czs = {-s, s, s, -s};
            float u0 = this.getU0(), u1 = this.getU1(), v0 = this.getV0(), v1 = this.getV1();
            float[] us = {u1, u1, u0, u0};
            float[] vs = {v1, v0, v0, v1};
            int light = FULL_BRIGHT;
            // both sides so it is visible whatever the culling state is
            for (int pass = 0; pass < 2; pass++) {
                for (int k = 0; k < 4; k++) {
                    int i = pass == 0 ? k : 3 - k;
                    float lx = cxs[i] * cos - czs[i] * sin;
                    float lz = cxs[i] * sin + czs[i] * cos;
                    vc.vertex(cx + lx, cy, cz + lz).uv(us[i], vs[i]).color(this.rCol, this.gCol, this.bCol, this.alpha).uv2(light).endVertex();
                }
            }
        }

        @Override
        public ParticleRenderType getRenderType() { return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT; }

        static final class Provider implements ParticleProvider<SimpleParticleType> {
            private final SpriteSet sprites;

            Provider(SpriteSet sprites) { this.sprites = sprites; }

            @Override
            public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z,
                                           double r, double g, double b) {
                return new RuneCircle(level, x, y, z, r, g, b, sprites);
            }
        }
    }

    /** Small glowing mote that drifts and fades. */
    static final class Spark extends TextureSheetParticle {
        Spark(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet sprites) {
            super(level, x, y, z, vx, vy, vz);
            this.xd = vx + (this.random.nextDouble() - 0.5) * 0.02;
            this.yd = vy + (this.random.nextDouble() - 0.5) * 0.02;
            this.zd = vz + (this.random.nextDouble() - 0.5) * 0.02;
            this.lifetime = 10 + this.random.nextInt(10);
            this.quadSize = 0.07F + this.random.nextFloat() * 0.07F;
            this.gravity = 0.0F;
            this.friction = 0.92F;
            this.hasPhysics = false;
            this.rCol = 1.0F;
            this.gCol = 0.93F;
            this.bCol = 0.62F;
            this.pickSprite(sprites);
        }

        @Override
        public void tick() {
            super.tick();
            this.alpha = Math.max(0.0F, 1.0F - (float) this.age / (float) this.lifetime);
        }

        @Override
        public ParticleRenderType getRenderType() { return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT; }

        @Override
        protected int getLightColor(float pt) { return FULL_BRIGHT; }

        static final class Provider implements ParticleProvider<SimpleParticleType> {
            private final SpriteSet sprites;

            Provider(SpriteSet sprites) { this.sprites = sprites; }

            @Override
            public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z,
                                           double vx, double vy, double vz) {
                return new Spark(level, x, y, z, vx, vy, vz, sprites);
            }
        }
    }
}

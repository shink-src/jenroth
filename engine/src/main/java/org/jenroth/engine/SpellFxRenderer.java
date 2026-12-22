package org.jenroth.engine;

import static org.jenroth.engine.AssetsManager.assets;
import static org.jenroth.engine.Mm7_data._4E94D3_light_type;
import static org.jenroth.engine.Mm7_data.pPlayerPortraitsXCoords_For_PlayerBuffAnimsDrawing;
import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.Timer.animTimer;
import static org.jenroth.engine.Timer.gameTimer;
import static org.jenroth.engine.graphics.Camera3D.pCamera3D;
import static org.jenroth.engine.graphics.Lighting.pMobileLightsStack;
import static org.jenroth.engine.graphics.ParticleFlag.ParticleType_Ascending;
import static org.jenroth.engine.graphics.ParticleFlag.ParticleType_Bitmap;
import static org.jenroth.engine.graphics.ParticleFlag.ParticleType_Dropping;
import static org.jenroth.engine.graphics.ParticleFlag.ParticleType_Rotating;
import static org.jenroth.engine.graphics.ParticleFlag.ParticleType_Sprite;
import static org.jenroth.engine.graphics.SpriteFrameTable.pSpriteFrameTable;
import static org.jenroth.engine.graphics.renderer.Renderer.render;
import static org.jenroth.engine.random.EngineRandom.vrng;
import static org.jenroth.engine.tables.IconFrameTable.pIconsFrameTable;
import static org.jenroth.library.color.ColorTable.colorTable;

import org.jenroth.core.time.Duration;
import org.jenroth.engine.graphics.GraphicsImage;
import org.jenroth.engine.graphics.ParticleEngine;
import org.jenroth.engine.graphics.Particle_sw;
import org.jenroth.engine.graphics.RenderVertexSoft;
import org.jenroth.engine.graphics.SpriteFrame;
import org.jenroth.engine.objects.Actor;
import org.jenroth.engine.objects.SpriteId;
import org.jenroth.engine.objects.SpriteObject;
import org.jenroth.engine.spells.SpellId;
import org.jenroth.library.color.Color;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.library.geometry.Vec3f;
import org.jenroth.utility.Flags;

public class SpellFxRenderer {
    public static class PlayerBuffAnim {
        public short bRender = 0;
        public short field_2 = 0;
        public Duration uSpellAnimTimeElapsed = new Duration();
        public Duration uSpellAnimTime = new Duration();
        public int uSpellIconID = 0;

        public PlayerBuffAnim copy() {
            PlayerBuffAnim result = new PlayerBuffAnim();
            result.bRender = bRender;
            result.field_2 = field_2;
            result.uSpellAnimTimeElapsed = uSpellAnimTimeElapsed;
            result.uSpellAnimTime = uSpellAnimTime;
            result.uSpellIconID = uSpellIconID;
            return result;
        }
    }

    public static class ProjectileAnim {
        public float srcX = 0;
        public float srcY = 0;
        public float srcZ = 0;
        public float dstX = 0;
        public float dstY = 0;
        public float dstZ = 0;
        public GraphicsImage texture = null;

        public ProjectileAnim copy() {
            ProjectileAnim result = new ProjectileAnim();
            result.srcX = srcX;
            result.srcY = srcY;
            result.srcZ = srcZ;
            result.dstX = dstX;
            result.dstY = dstY;
            result.dstZ = dstZ;
            result.texture = texture;
            return result;
        }
    }

    public static class stru6_stru2 {
        public float flt_0_x = 0;
        public float flt_4_y = 0;
        public float flt_8_z = 0;
        public int field_C = 0;
    }

    public int field_0 = 0; // count of have many stored in array_4
    public final stru6_stru2[] array_4 = new stru6_stru2[32]; // stores source position

    public int field_204 = 0; // fireball sphere tally

    public final PlayerBuffAnim[] pCharacterBuffs = new PlayerBuffAnim[4];
    public final ProjectileAnim[] pProjectiles = new ProjectileAnim[32];
    public int uNumProjectiles = 0;
    public SpellFX_Billboard _spellFXSphereInstance = null;
    public int field_5D0 = 0;
    public Duration uAnimLength = new Duration();
    public Duration uFadeTime = new Duration();
    public Duration uFadeLength = new Duration();
    public Color uFadeColor = new Color();
    public GraphicsImage effpar01; // trail fire
    public GraphicsImage effpar02;
    public GraphicsImage effpar03; // trail particle
    public int _unused_uSpriteID_sp57c = 0;
    public int field_5F4 = 0;

    public ParticleEngine particle_engine = null;

    //----- (004A7155) --------------------------------------------------------
    public SpellFxRenderer(ParticleEngine particle_engine) {
        for (int i = 0; i < array_4.length; i++)
            array_4[i] = new stru6_stru2();
        for (int i = 0; i < pProjectiles.length; i++)
            pProjectiles[i] = new ProjectileAnim();
        resetPlayerBuffAnims();

        this.particle_engine = particle_engine;

        _spellFXSphereInstance = new SpellFX_Billboard();
    }

    //----- (004A71FE) --------------------------------------------------------
    public void DoAddProjectile(float srcX, float srcY, float srcZ, float dstX, float dstY, float dstZ,
            GraphicsImage texture) {
        if (uNumProjectiles < 32) {
            pProjectiles[uNumProjectiles].srcX = srcX;
            pProjectiles[uNumProjectiles].srcY = srcY;
            pProjectiles[uNumProjectiles].srcZ = srcZ;
            pProjectiles[uNumProjectiles].dstX = dstX;
            pProjectiles[uNumProjectiles].dstY = dstY;
            pProjectiles[uNumProjectiles].dstZ = dstZ;
            pProjectiles[uNumProjectiles].texture = texture;
            uNumProjectiles++;
        }
    }

    //----- (004A7298) --------------------------------------------------------
    public void DrawProjectiles() {
        RenderVertexSoft[] v = {new RenderVertexSoft(), new RenderVertexSoft()};

        for (int i = 0; i < uNumProjectiles; ++i) {
            ProjectileAnim p = pProjectiles[i];

            v[0].vWorldPosition = new Vec3f(p.srcX, p.srcY, p.srcZ);
            v[1].vWorldPosition = new Vec3f(p.dstX, p.dstY, p.dstZ);
            pCamera3D.ViewTransform(v, 2);

            ClipProjectileToViewPlane(v);

            pCamera3D.Project(v, 2, false);

            // 20.0f is width scaling factor
            float dstWidthScale = pCamera3D.ViewPlaneDistPixels / v[1].vWorldViewPosition.x() * 20.0f;
            float srcWidthScale = pCamera3D.ViewPlaneDistPixels / v[0].vWorldViewPosition.x() * 20.0f;
            render.DrawProjectile(v[0].vWorldViewProj.x(), v[0].vWorldViewProj.y(),
                    v[0].vWorldViewPosition.x(), srcWidthScale,
                    v[1].vWorldViewProj.x(), v[1].vWorldViewProj.y(),
                    v[1].vWorldViewPosition.x(), dstWidthScale, p.texture);
        }
    }

    //----- (004A73AA) --------------------------------------------------------
    public void _4A73AA_hanging_trace_particles___like_fire_strike_ice_blast_etc(SpriteObject a2, Color uDiffuse,
            GraphicsImage texture) {
        // check if enough time has passed to add particle into the trail
        if (a2._lastParticleTime.plus(a2._ticksPerParticle).compareTo(animTimer.time()) < 0) {
            a2._lastParticleTime = a2._lastParticleTime.plus(a2._ticksPerParticle);
        } else {
            return;
        }

        Particle_sw local_0 = new Particle_sw();
        local_0.type = Flags.of(ParticleType_Bitmap, ParticleType_Rotating, ParticleType_Ascending);
        local_0.uDiffuse = uDiffuse;
        local_0.particle_size = 1.0f;
        local_0.texture = texture;

        if (a2.field_54 != 0) {
            stru6_stru2 v7 = array_4[a2.field_54 & 0x1F];
            float x = (a2.vPosition.x() - v7.flt_0_x) * 0.5f + v7.flt_0_x;
            float y = (a2.vPosition.y() - v7.flt_4_y) * 0.5f + v7.flt_4_y;
            float z = (a2.vPosition.z() - v7.flt_8_z) * 0.5f + v7.flt_8_z;
            local_0.x = x + 4.0f;
            local_0.y = y;
            local_0.z = z;
            // was either 750 or 1250 ms, we made it into [750, 1250).
            local_0.timeToLive = Duration.randomRealtimeMilliseconds(vrng, 750, 1250);
            particle_engine.AddParticle(local_0);
            local_0.x = x - 4.0f;
            particle_engine.AddParticle(local_0);
            local_0.x = a2.vPosition.x() + 4.0f;
            local_0.y = a2.vPosition.y();
            local_0.z = a2.vPosition.z();
            particle_engine.AddParticle(local_0);
            local_0.x = a2.vPosition.x() - 4.0f;
            particle_engine.AddParticle(local_0);
            storeSourcePosition(a2);
        } else {
            a2.field_54 = field_0++;
            storeSourcePosition(a2);
            local_0.x = a2.vPosition.x() + 4.0f;
            local_0.y = a2.vPosition.y();
            local_0.z = a2.vPosition.z();
            local_0.timeToLive = Duration.randomRealtimeSeconds(vrng, 1, 2);
            particle_engine.AddParticle(local_0);
            local_0.x = a2.vPosition.x() - 4.0f;
            particle_engine.AddParticle(local_0);
        }
    }

    private void storeSourcePosition(SpriteObject sprite) {
        stru6_stru2 slot = array_4[sprite.field_54 & 0x1F];
        slot.flt_0_x = sprite.vPosition.x();
        slot.flt_4_y = sprite.vPosition.y();
        slot.flt_8_z = sprite.vPosition.z();
    }

    //----- (004A75CC) --------------------------------------------------------
    public void _4A75CC_single_spell_collision_particle(SpriteObject a1, Color uDiffuse, GraphicsImage texture) {
        Particle_sw local_0 = new Particle_sw();
        local_0.type = Flags.of(ParticleType_Bitmap, ParticleType_Rotating, ParticleType_Dropping);
        local_0.x = a1.vPosition.x();
        local_0.y = a1.vPosition.y();
        local_0.z = a1.vPosition.z();
        local_0.uDiffuse = uDiffuse;
        local_0.timeToLive = Duration.randomRealtimeSeconds(vrng, 1, 2);
        local_0.texture = texture;
        local_0.particle_size = 1.0f;
        addScatteredParticles(local_0);
    }

    private void addScatteredParticles(Particle_sw particle) {
        for (int i = 0; i < 10; i++) {
            particle.shiftX = vrng.random(0x200) - 255.0f;
            particle.shiftY = vrng.random(0x200) - 255.0f;
            particle.shiftZ = vrng.random(0x200) - 255.0f;
            particle_engine.AddParticle(particle);
        }
    }

    public void _4A7688_fireball_collision_particle(SpriteObject a2) {
        double v3 = (double) a2.timeSinceCreated.ticks() / (double) a2.GetLifetime().ticks();
        double v4;
        if (v3 >= 0.75) {
            v4 = (1.0 - v3) * 4.0;
        } else {
            v4 = v3 * 1.333333333333333;
        }

        Particle_sw local_0 = new Particle_sw();
        local_0.type = Flags.of(ParticleType_Bitmap, ParticleType_Rotating, ParticleType_Dropping);
        local_0.uDiffuse = colorTable.OrangeyRed;
        local_0.x = a2.vPosition.x();
        local_0.y = a2.vPosition.y();
        local_0.z = a2.vPosition.z();
        local_0.timeToLive = Duration.randomRealtimeSeconds(vrng, 1, 2);
        local_0.texture = this.effpar01;
        local_0.particle_size = 1.0f;

        // 10 fireball sparks
        addScatteredParticles(local_0);

        _spellFXSphereInstance._47829F_sphere_particle(a2.vPosition,
                (float) Math.floor((float) (0.5f + (512.0 * v3))),
                ModulateColor(colorTable.OrangeyRed, (float) v4));
    }

    public void _4A77FD_implosion_particle_d3d(SpriteObject a1) {
        double v4 = (double) a1.timeSinceCreated.ticks() / (double) a1.GetLifetime().ticks();
        double v5;
        if (v4 >= 0.75) {
            v5 = v4 * 4.0;
        } else {
            v5 = v4 * 1.333333333333333;
        }

        _spellFXSphereInstance._47829F_sphere_particle(a1.vPosition,
                (float) Math.floor((float) (0.5f + (512.0f - v4 * 512.0f))),
                ModulateColor(colorTable.MediumGrey, (float) v5));
    }

    //----- (004A7948) --------------------------------------------------------
    public void _4A7948_mind_blast_after_effect(SpriteObject a1) {
        Particle_sw Dst = new Particle_sw();
        Dst.type = Flags.of(ParticleType_Sprite, ParticleType_Rotating, ParticleType_Dropping);
        Dst.uDiffuse = colorTable.MediumGrey;
        Dst.x = a1.vPosition.x();
        Dst.y = a1.vPosition.y();
        Dst.z = a1.vPosition.z();
        Dst.texture = a1.spriteFrame().sprites[0];
        Dst.particle_size = 1.0f;
        Dst.timeToLive = Duration.randomRealtimeSeconds(vrng, 1, 2);
        addScatteredParticles(Dst);
    }

    //----- (004A7A27) --------------------------------------------------------
    public boolean AddMobileLight(SpriteObject a1, Color uDiffuse, int uRadius) {
        return pMobileLightsStack.AddLight(a1.vPosition, a1.uSectorID, uRadius, uDiffuse, (byte) _4E94D3_light_type);
    }

    //----- (004A7A66) --------------------------------------------------------
    public void _4A7A66_miltiple_spell_collision_partifles___like_after_sparks_or_lightning(SpriteObject a1,
            Color uDiffuse, GraphicsImage texture, float a4) {
        Particle_sw local_0 = new Particle_sw();
        local_0.type = Flags.of(ParticleType_Bitmap, ParticleType_Rotating, ParticleType_Dropping);
        local_0.x = a1.vPosition.x();
        local_0.y = a1.vPosition.y();
        local_0.uDiffuse = uDiffuse;
        local_0.z = (int) a1.vPosition.z() + 32;
        local_0.particle_size = 1.0f;
        local_0.timeToLive = Duration.randomRealtimeSeconds(vrng, 1, 2);
        local_0.texture = texture;

        float diagonal = (float) (0.70710677 * a4);
        float[][] directions = {
                {0, a4}, {diagonal, diagonal}, {a4, 0}, {diagonal, -diagonal},
                {0, -a4}, {-diagonal, -diagonal}, {-a4, 0}, {-diagonal, diagonal},
        };
        for (float[] direction : directions) {
            local_0.shiftX = direction[0];
            local_0.shiftY = direction[1];
            local_0.shiftZ = a4;
            particle_engine.AddParticle(local_0);
        }
    }

    public void _4A7C07_stun_spell_fx(SpriteObject a2) {
        Particle_sw local_0 = new Particle_sw();
        local_0.type = Flags.of(ParticleType_Sprite);
        local_0.uDiffuse = colorTable.White;

        if (a2.field_54 != 0) {
            stru6_stru2 v6 = array_4[a2.field_54 & 0x1F];
            local_0.x = (a2.vPosition.x() - v6.flt_0_x) * 0.5f + v6.flt_0_x;
            local_0.y = (a2.vPosition.y() - v6.flt_4_y) * 0.5f + v6.flt_4_y;
            local_0.z = (a2.vPosition.z() - v6.flt_8_z) * 0.5f + v6.flt_8_z;

            local_0.particle_size = 3.0f;
            local_0.timeToLive = Duration.randomRealtimeMilliseconds(vrng, 500, 1000);
            local_0.texture = a2.spriteFrame().sprites[0];
            local_0.paletteID = a2.spriteFrame().paletteId;
            particle_engine.AddParticle(local_0);
            local_0.particle_size = 2.0f; // was 4.0 - reduce size of stun ring
            local_0.x = a2.vPosition.x();
            local_0.y = a2.vPosition.y();
            local_0.z = a2.vPosition.z();
            local_0.timeToLive = Duration.randomRealtimeMilliseconds(vrng, 500, 1000);
            particle_engine.AddParticle(local_0);
            storeSourcePosition(a2);
        } else {
            a2.field_54 = field_0++;
            storeSourcePosition(a2);
            local_0.particle_size = 1.0f; // was 2.0 - reduce size of stun ring
            local_0.x = a2.vPosition.x();
            local_0.y = a2.vPosition.y();
            local_0.z = a2.vPosition.z();
            local_0.timeToLive = Duration.randomRealtimeMilliseconds(vrng, 500, 1000);
            local_0.texture = a2.spriteFrame().sprites[0];
            local_0.paletteID = a2.spriteFrame().paletteId;
            particle_engine.AddParticle(local_0);
        }
    }

    //----- (004A7E05) --------------------------------------------------------
    public void AddProjectile(SpriteObject a2, int a3, GraphicsImage texture) {
        if (a2.field_54 != 0) {
            stru6_stru2 source = array_4[a2.field_54 & 0x1F];
            DoAddProjectile(source.flt_0_x, source.flt_4_y, source.flt_8_z,
                    a2.vPosition.x(), a2.vPosition.y(), a2.vPosition.z(), texture);
        } else {
            a2.field_54 = field_0++;
            storeSourcePosition(a2);
        }
    }

    public void resetProjectiles() {
        uNumProjectiles = 0;
    }

    //----- (004A7E89) --------------------------------------------------------
    public void sparklesOnActorAfterItCastsBuff(Actor pActor, Color uDiffuse) {
        Particle_sw particle = new Particle_sw();

        particle.type = Flags.of(ParticleType_Bitmap, ParticleType_Rotating, ParticleType_Ascending);
        particle.timeToLive = Duration.randomRealtimeSeconds(vrng, 1, 2);
        particle.texture = this.effpar02;
        particle.particle_size = 1.0f;

        for (int i = 0; i < 50; i++) {
            particle.x = vrng.random(256) + pActor.pos.x() - 127;
            particle.y = vrng.random(256) + pActor.pos.y() - 127;
            particle.z = vrng.random(256) + pActor.pos.z();
            if (!uDiffuse.equals(new Color())) {
                particle.uDiffuse = uDiffuse;
            } else {
                // TODO(Nik-RE-dev): check colour format
                particle.uDiffuse = new Color(vrng.random(0x100), vrng.random(0x100), vrng.random(0x100),
                        vrng.random(0x100));
            }
            particle_engine.AddParticle(particle);
        }
    }

    /**
     * Adds one rising fire particle, the kind burning decorations and fire trails emit.
     *
     * @param pos                       World position of the particle.
     */
    public void addFireParticle(Vec3f pos) {
        Particle_sw particle = new Particle_sw();
        particle.type = Flags.of(ParticleType_Bitmap, ParticleType_Rotating, ParticleType_Ascending);
        particle.uDiffuse = colorTable.OrangeyRed;
        particle.x = pos.x();
        particle.y = pos.y();
        particle.z = pos.z();
        particle.particle_size = 1.0f;
        particle.timeToLive = Duration.randomRealtimeSeconds(vrng, 1, 2); // was either 1 or 2 secs, we made it
                                                                          // into [1, 2).
        particle.texture = effpar01;
        particle_engine.AddParticle(particle);
    }

    //----- (004A7F74) --------------------------------------------------------
    public void _4A7F74(int x, int y, int z) {
        Particle_sw local_0 = new Particle_sw();
        local_0.type = Flags.of(ParticleType_Bitmap, ParticleType_Rotating, ParticleType_Dropping);
        local_0.uDiffuse = colorTable.MediumGrey;
        local_0.particle_size = 1.0f;
        int v6 = 8;
        local_0.timeToLive = Duration.randomRealtimeSeconds(vrng, 1, 2);

        double v12 = (float) x;
        local_0.texture = this.effpar01;
        double v11 = (float) y;
        do {
            local_0.x = (float) (vrng.randomFloat() * 40.0f - 20.0f + v12);
            local_0.z = (float) z;
            local_0.y = (float) (vrng.randomFloat() * 40.0f - 20.0f + v11);
            local_0.shiftX = vrng.randomFloat() * 400.0f - 200.0f;
            local_0.shiftY = vrng.randomFloat() * 400.0f - 200.0f;
            local_0.shiftZ = vrng.randomFloat() * 150.0f + 50.0f;
            particle_engine.AddParticle(local_0);
            --v6;
        } while (v6 != 0);
    }

    //----- (004A806F) --------------------------------------------------------
    public float _4A806F_get_mass_distortion_value(Actor pActor) {
        if (!pActor.massDistortionTime.isNonZero())
            return 1.0f;

        assert pActor.massDistortionTime.compareTo(animTimer.time()) <= 0;

        // That's one hell of a weird animation curve: https://tinyurl.com/5zu7ex2p.
        float v3 = 1.0f - animTimer.time().minus(pActor.massDistortionTime).realtimeSecondsFloat();
        if (v3 > 0.5f) {
            float v2 = (v3 - 0.5f) * (v3 - 0.5f) / 0.25f;
            return 0.2f + v2 * 0.8f;
        } else if (v3 > 0) {
            float v2 = v3 * v3 / 0.25f;
            return 1.0f - v2 * 0.8f;
        } else {
            pActor.massDistortionTime = new Duration();
            return 1.0f;
        }
    }

    //----- (004A81CA) --------------------------------------------------------
    public boolean RenderAsSprite(SpriteObject a2) {
        switch (a2.spriteId.value()) {
            case SpriteId.Values.SPRITE_PROJECTILE_AIR_BOLT, SpriteId.Values.SPRITE_PROJECTILE_SPIRIT_BOLT -> {
                trail(a2, colorTable.Azure, effpar01);
                return false;
            }
            case SpriteId.Values.SPRITE_PROJECTILE_AIR_BOLT_IMPACT,
                    SpriteId.Values.SPRITE_PROJECTILE_SPIRIT_BOLT_IMPACT -> {
                collision(a2, colorTable.Azure, effpar01);
                return true;
            }
            case SpriteId.Values.SPRITE_PROJECTILE_EARTH_BOLT -> {
                trail(a2, colorTable.CarnabyTan, effpar01);
                return false;
            }
            case SpriteId.Values.SPRITE_PROJECTILE_EARTH_BOLT_IMPACT,
                    SpriteId.Values.SPRITE_SPELL_EARTH_ROCK_BLAST_IMPACT -> {
                collision(a2, colorTable.CarnabyTan, effpar01);
                return false;
            }
            case SpriteId.Values.SPRITE_PROJECTILE_FIRE_BOLT -> {
                trail(a2, colorTable.OrangeyRed, effpar01);
                return false;
            }
            case SpriteId.Values.SPRITE_PROJECTILE_FIRE_BOLT_IMPACT,
                    SpriteId.Values.SPRITE_SPELL_FIRE_IMMOLATION -> {
                collision(a2, colorTable.OrangeyRed, effpar01);
                return false;
            }
            case SpriteId.Values.SPRITE_PROJECTILE_WATER_BOLT -> {
                trail(a2, colorTable.ScienceBlue, effpar01);
                return false;
            }
            case SpriteId.Values.SPRITE_PROJECTILE_WATER_BOLT_IMPACT -> {
                collision(a2, colorTable.ScienceBlue, effpar01);
                return false;
            }
            case SpriteId.Values.SPRITE_PROJECTILE_BODY_BOLT -> {
                trail(a2, colorTable.GreenTeal, effpar01);
                return false;
            }
            case SpriteId.Values.SPRITE_PROJECTILE_BODY_BOLT_IMPACT -> {
                collision(a2, colorTable.GreenTeal, effpar01);
                return false;
            }
            case SpriteId.Values.SPRITE_PROJECTILE_MIND_BOLT -> {
                trail(a2, colorTable.DirtyYellow, effpar01);
                return false;
            }
            case SpriteId.Values.SPRITE_PROJECTILE_MIND_BOLT_IMPACT -> {
                collision(a2, colorTable.DirtyYellow, effpar01);
                return false;
            }
            case SpriteId.Values.SPRITE_PROJECTILE_LIGHT_BOLT -> {
                trail(a2, colorTable.White, effpar01);
                return false;
            }
            case SpriteId.Values.SPRITE_PROJECTILE_LIGHT_BOLT_IMPACT -> {
                collision(a2, colorTable.White, effpar01);
                return false;
            }
            case SpriteId.Values.SPRITE_PROJECTILE_DARK_BOLT,
                    SpriteId.Values.SPRITE_SPELL_EARTH_DEATH_BLOSSOM_FALLOUT -> {
                trail(a2, colorTable.MediumGrey, effpar01);
                return false;
            }
            case SpriteId.Values.SPRITE_PROJECTILE_DARK_BOLT_IMPACT,
                    SpriteId.Values.SPRITE_SPELL_DARK_SHARPMETAL_IMPACT -> {
                collision(a2, colorTable.MediumGrey, effpar01);
                return false;
            }
            case SpriteId.Values.SPRITE_PROJECTILE_ARROW, SpriteId.Values.SPRITE_PROJECTILE_FLAMING_ARROW,
                    SpriteId.Values.SPRITE_PROJECTILE_BLASTER -> {
                return true;
            }
            case SpriteId.Values.SPRITE_PROJECTILE_BLASTER_IMPACT -> {
                AddMobileLight(a2, colorTable.Red, 256);
                return false;
            }
            case SpriteId.Values.SPRITE_OBJECT_EXPLODE_IMPACT -> {
                AddMobileLight(a2, colorTable.OrangeyRed, 256);
                return true;
            }
            case SpriteId.Values.SPRITE_546, SpriteId.Values.SPRITE_547, SpriteId.Values.SPRITE_548,
                    SpriteId.Values.SPRITE_549, SpriteId.Values.SPRITE_551, SpriteId.Values.SPRITE_552,
                    SpriteId.Values.SPRITE_553, SpriteId.Values.SPRITE_554, SpriteId.Values.SPRITE_557,
                    SpriteId.Values.SPRITE_558, SpriteId.Values.SPRITE_559, SpriteId.Values.SPRITE_560,
                    SpriteId.Values.SPRITE_561, SpriteId.Values.SPRITE_562, SpriteId.Values.SPRITE_563,
                    SpriteId.Values.SPRITE_564, SpriteId.Values.SPRITE_565, SpriteId.Values.SPRITE_566,
                    SpriteId.Values.SPRITE_567, SpriteId.Values.SPRITE_568, SpriteId.Values.SPRITE_569,
                    SpriteId.Values.SPRITE_570, SpriteId.Values.SPRITE_571, SpriteId.Values.SPRITE_572,
                    SpriteId.Values.SPRITE_573, SpriteId.Values.SPRITE_574, SpriteId.Values.SPRITE_575,
                    SpriteId.Values.SPRITE_576, SpriteId.Values.SPRITE_577, SpriteId.Values.SPRITE_578,
                    SpriteId.Values.SPRITE_579, SpriteId.Values.SPRITE_580, SpriteId.Values.SPRITE_581,
                    SpriteId.Values.SPRITE_582, SpriteId.Values.SPRITE_583, SpriteId.Values.SPRITE_584,
                    SpriteId.Values.SPRITE_585, SpriteId.Values.SPRITE_586, SpriteId.Values.SPRITE_587,
                    SpriteId.Values.SPRITE_588, SpriteId.Values.SPRITE_589, SpriteId.Values.SPRITE_590,
                    SpriteId.Values.SPRITE_591, SpriteId.Values.SPRITE_592, SpriteId.Values.SPRITE_593,
                    SpriteId.Values.SPRITE_594, SpriteId.Values.SPRITE_595, SpriteId.Values.SPRITE_596,
                    SpriteId.Values.SPRITE_597, SpriteId.Values.SPRITE_598, SpriteId.Values.SPRITE_599 -> {
                collision(a2, colorTable.OrangeyRed, effpar01);
                return false;
            }
            case SpriteId.Values.SPRITE_TRAP_FIRE, SpriteId.Values.SPRITE_TRAP_LIGHTNING,
                    SpriteId.Values.SPRITE_TRAP_COLD, SpriteId.Values.SPRITE_TRAP_BODY -> {
                return true;
            }
            case SpriteId.Values.SPRITE_SPELL_FIRE_FIRE_BOLT, SpriteId.Values.SPRITE_SPELL_FIRE_FIREBALL -> {
                trail(a2, colorTable.OrangeyRed, effpar01);
                AddMobileLight(a2, colorTable.OrangeyRed, 256);
                return false;
            }
            case SpriteId.Values.SPRITE_SPELL_FIRE_FIRE_BOLT_IMPACT -> {
                collision(a2, colorTable.OrangeyRed, effpar01);
                AddMobileLight(a2, colorTable.OrangeyRed, 256);
                return false;
            }
            case SpriteId.Values.SPRITE_SPELL_FIRE_FIREBALL_IMPACT -> {
                AddMobileLight(a2, colorTable.OrangeyRed, 256);
                if (a2.spell_caster_pid.type() != ObjectType.OBJECT_Sprite && field_204 != 4) {
                    field_204++;
                    _4A7688_fireball_collision_particle(a2);
                }
                return true; // sphere and sprite
            }
            case SpriteId.Values.SPRITE_SPELL_FIRE_FIRE_SPIKE -> {
                return true;
            }
            case SpriteId.Values.SPRITE_SPELL_FIRE_FIRE_SPIKE_IMPACT -> {
                burst(a2, colorTable.OrangeyRed, effpar01, 250.0f);
                AddMobileLight(a2, colorTable.OrangeyRed, 256);
                return false;
            }
            case SpriteId.Values.SPRITE_SPELL_FIRE_METEOR_SHOWER -> {
                return true;
            }
            case SpriteId.Values.SPRITE_SPELL_FIRE_METEOR_SHOWER_1 -> {
                burst(a2, colorTable.OrangeyRed, effpar01, 300.0f);
                burst(a2, colorTable.OrangeyRed, effpar01, 250.0f);
                burst(a2, colorTable.OrangeyRed, effpar01, 200.0f);
                AddMobileLight(a2, colorTable.OrangeyRed, 256);
                return false;
            }
            case SpriteId.Values.SPRITE_SPELL_FIRE_INFERNO -> {
                burst(a2, colorTable.OrangeyRed, effpar01, 250.0f);
                return false;
            }
            case SpriteId.Values.SPRITE_SPELL_FIRE_INCINERATE -> {
                return true;
            }
            case SpriteId.Values.SPRITE_SPELL_FIRE_INCINERATE_IMPACT -> {
                collision(a2, colorTable.OrangeyRed, effpar01);
                collision(a2, colorTable.OrangeyRed, effpar01);
                AddMobileLight(a2, colorTable.OrangeyRed, 256);
                return false;
            }
            case SpriteId.Values.SPRITE_SPELL_AIR_SPARKS -> {
                return true;
            }
            case SpriteId.Values.SPRITE_SPELL_AIR_SPARKS_POP -> {
                burst(a2, colorTable.MustardYellow, effpar02, 200.0f);
                return false;
            }
            case SpriteId.Values.SPRITE_SPELL_AIR_LIGHTNING_BOLT -> {
                AddProjectile(a2, 100, assets.getBitmap("sp18h" + vrng.randomInSegment(1, 6)));
                return false;
            }
            case SpriteId.Values.SPRITE_SPELL_AIR_LIGHTNING_BOLT_IMPACT -> {
                burst(a2, colorTable.MustardYellow, effpar02, 200.0f);
                AddMobileLight(a2, colorTable.MustardYellow, 256);
                return false;
            }
            case SpriteId.Values.SPRITE_SPELL_AIR_IMPLOSION, SpriteId.Values.SPRITE_SPELL_AIR_IMPLOSION_IMPACT -> {
                _4A77FD_implosion_particle_d3d(a2);
                return false;
            }
            case SpriteId.Values.SPRITE_SPELL_AIR_STARBURST -> {
                return true;
            }
            case SpriteId.Values.SPRITE_SPELL_AIR_STARBURST_1 -> {
                burst(a2, colorTable.MustardYellow, effpar01, 200.0f);
                AddMobileLight(a2, colorTable.MustardYellow, 256);
                return false;
            }
            case SpriteId.Values.SPRITE_SPELL_WATER_POISON_SPRAY,
                    SpriteId.Values.SPRITE_SPELL_WATER_ACID_BURST -> {
                trail(a2, colorTable.GreenTeal, effpar01);
                AddMobileLight(a2, colorTable.GreenTeal, 256);
                return false;
            }
            case SpriteId.Values.SPRITE_SPELL_WATER_POISON_SPRAY_IMPACT -> {
                collision(a2, colorTable.GreenTeal, effpar01);
                AddMobileLight(a2, colorTable.GreenTeal, 256);
                return false;
            }
            case SpriteId.Values.SPRITE_SPELL_WATER_ICE_BOLT -> {
                return true;
            }
            case SpriteId.Values.SPRITE_SPELL_WATER_ICE_BOLT_IMPACT,
                    SpriteId.Values.SPRITE_SPELL_WATER_ICE_BLAST_IMPACT -> {
                collision(a2, colorTable.CarolinaBlue, effpar01);
                AddMobileLight(a2, colorTable.CarolinaBlue, 256);
                return false;
            }
            case SpriteId.Values.SPRITE_SPELL_WATER_ACID_BURST_IMPACT -> {
                return true;
            }
            case SpriteId.Values.SPRITE_SPELL_WATER_ICE_BLAST -> {
                return true;
            }
            case SpriteId.Values.SPRITE_SPELL_WATER_ICE_BLAST_FALLOUT -> {
                trail(a2, colorTable.CarolinaBlue, effpar01);
                return false;
            }
            case SpriteId.Values.SPRITE_SPELL_EARTH_STUN -> {
                _4A7C07_stun_spell_fx(a2);
                return false;
            }
            case SpriteId.Values.SPRITE_SPELL_EARTH_DEADLY_SWARM,
                    SpriteId.Values.SPRITE_SPELL_EARTH_DEADLY_SWARM_IMPACT -> {
                return true;
            }
            case SpriteId.Values.SPRITE_SPELL_EARTH_ROCK_BLAST, SpriteId.Values.SPRITE_SPELL_EARTH_TELEKINESIS,
                    SpriteId.Values.SPRITE_SPELL_EARTH_BLADES -> {
                return true;
            }
            case SpriteId.Values.SPRITE_SPELL_EARTH_BLADES_IMPACT,
                    SpriteId.Values.SPRITE_SPELL_MIND_MIND_BLAST_IMPACT -> {
                _4A7948_mind_blast_after_effect(a2);
                return false;
            }
            case SpriteId.Values.SPRITE_SPELL_EARTH_DEATH_BLOSSOM -> {
                trail(a2, colorTable.MediumGrey, effpar01);
                return true;
            }
            case SpriteId.Values.SPRITE_SPELL_EARTH_DEATH_BLOSSOM_IMPACT -> {
                burst(a2, colorTable.MediumGrey, effpar01, 200.0f);
                return false;
            }
            case SpriteId.Values.SPRITE_SPELL_EARTH_MASS_DISTORTION -> {
                return false;
            }
            case SpriteId.Values.SPRITE_SPELL_MIND_MIND_BLAST, SpriteId.Values.SPRITE_SPELL_MIND_TELEPATHY,
                    SpriteId.Values.SPRITE_SPELL_MIND_BERSERK, SpriteId.Values.SPRITE_SPELL_MIND_CHARM,
                    SpriteId.Values.SPRITE_SPELL_MIND_MASS_FEAR, SpriteId.Values.SPRITE_SPELL_MIND_ENSLAVE,
                    SpriteId.Values.SPRITE_SPELL_MIND_PSYCHIC_SHOCK -> {
                return true;
            }
            case SpriteId.Values.SPRITE_SPELL_BODY_HARM -> {
                AddMobileLight(a2, colorTable.GreenishBrown, 128);
                return true;
            }
            case SpriteId.Values.SPRITE_SPELL_BODY_HARM_IMPACT -> {
                collision(a2, colorTable.BloodRed, effpar01);
                return false;
            }
            case SpriteId.Values.SPRITE_SPELL_BODY_FLYING_FIST -> {
                return true;
            }
            case SpriteId.Values.SPRITE_SPELL_BODY_FLYING_FIST_IMPACT -> {
                collision(a2, colorTable.BloodRed, effpar01);
                AddMobileLight(a2, colorTable.BloodRed, 256);
                return false;
            }
            case SpriteId.Values.SPRITE_SPELL_LIGHT_LIGHT_BOLT -> {
                trail(a2, colorTable.White, effpar03);
                AddMobileLight(a2, colorTable.White, 128);
                return false;
            }
            case SpriteId.Values.SPRITE_SPELL_LIGHT_LIGHT_BOLT_IMPACT -> {
                collision(a2, colorTable.White, effpar02);
                AddMobileLight(a2, colorTable.White, 256);
                return false;
            }
            case SpriteId.Values.SPRITE_SPELL_LIGHT_DESTROY_UNDEAD -> {
                AddMobileLight(a2, colorTable.White, 64);
                return false;
            }
            case SpriteId.Values.SPRITE_SPELL_LIGHT_PARALYZE, SpriteId.Values.SPRITE_SPELL_LIGHT_SUMMON_ELEMENTAL,
                    SpriteId.Values.SPRITE_SPELL_LIGHT_PRISMATIC_LIGHT -> {
                return true;
            }
            case SpriteId.Values.SPRITE_SPELL_LIGHT_SUNRAY -> {
                AddMobileLight(a2, colorTable.White, 128);
                AddProjectile(a2, 100, null);
                return false;
            }
            case SpriteId.Values.SPRITE_SPELL_LIGHT_SUNRAY_IMPACT -> {
                collision(a2, colorTable.White, effpar03);
                return false;
            }
            case SpriteId.Values.SPRITE_SPELL_DARK_REANIMATE, SpriteId.Values.SPRITE_SPELL_DARK_TOXIC_CLOUD,
                    SpriteId.Values.SPRITE_SPELL_DARK_SHRINKING_RAY,
                    SpriteId.Values.SPRITE_SPELL_DARK_CONTROL_UNDEAD, SpriteId.Values.SPRITE_SPELL_DARK_SHARPMETAL,
                    SpriteId.Values.SPRITE_SPELL_DARK_SACRIFICE, SpriteId.Values.SPRITE_SPELL_DARK_DRAGON_BREATH,
                    SpriteId.Values.SPRITE_SPELL_DARK_DRAGON_BREATH_1 -> {
                return true;
            }
            default -> {
                return false;
            }
        }
    }

    private void trail(SpriteObject sprite, Color color, GraphicsImage texture) {
        _4A73AA_hanging_trace_particles___like_fire_strike_ice_blast_etc(sprite, color, texture);
    }

    private void collision(SpriteObject sprite, Color color, GraphicsImage texture) {
        _4A75CC_single_spell_collision_particle(sprite, color, texture);
    }

    private void burst(SpriteObject sprite, Color color, GraphicsImage texture, float speed) {
        _4A7A66_miltiple_spell_collision_partifles___like_after_sparks_or_lightning(sprite, color, texture, speed);
    }

    //----- (004A89BD) --------------------------------------------------------
    public void SetPlayerBuffAnim(SpellId uSpellID, int uPlayerID) {
        PlayerBuffAnim pBuffAnim = pCharacterBuffs[uPlayerID];

        pBuffAnim.uSpellAnimTimeElapsed = new Duration();
        pBuffAnim.bRender = (short) (uSpellID != SpellId.SPELL_NONE ? 1 : 0);

        String iconName = switch (uSpellID) {
            case SPELL_DISEASE -> "zapp";
            case BECOME_MAGIC_GUILD_MEMBER, SPELL_AIR_FEATHER_FALL, SPELL_SPIRIT_DETECT_LIFE, SPELL_SPIRIT_FATE ->
                    "spboost1";
            case SPELL_QUEST_COMPLETED, SPELL_AIR_INVISIBILITY, SPELL_WATER_WATER_WALK, SPELL_SPIRIT_PRESERVATION ->
                    "spboost2";
            case SPELL_STAT_DECREASE, SPELL_LIGHT_HOUR_OF_POWER, SPELL_LIGHT_DAY_OF_THE_GODS,
                    SPELL_LIGHT_DAY_OF_PROTECTION, SPELL_LIGHT_DIVINE_INTERVENTION -> "spboost3";
            case SPELL_SPIRIT_REMOVE_CURSE, SPELL_MIND_REMOVE_FEAR, SPELL_BODY_CURE_WEAKNESS -> "spheal1";
            case SPELL_SPIRIT_SHARED_LIFE, SPELL_MIND_CURE_PARALYSIS, SPELL_MIND_CURE_INSANITY, SPELL_BODY_FIRST_AID,
                    SPELL_BODY_CURE_POISON, SPELL_BODY_CURE_DISEASE, SPELL_DARK_SACRIFICE -> "spheal2";
            case SPELL_BODY_POWER_CURE, SPELL_DARK_SOULDRINKER -> "spheal3";
            case SPELL_FIRE_PROTECTION_FROM_FIRE, SPELL_FIRE_IMMOLATION -> "spell03";
            case SPELL_FIRE_HASTE -> "spell05";
            case SPELL_AIR_PROTECTION_FROM_AIR -> "spell14";
            case SPELL_AIR_SHIELD -> "spell17";
            case SPELL_WATER_PROTECTION_FROM_WATER -> "spell25";
            case SPELL_EARTH_PROTECTION_FROM_EARTH -> "spell36";
            case SPELL_EARTH_STONESKIN -> "spell38";
            case SPELL_SPIRIT_BLESS -> "spell46";
            case SPELL_SPIRIT_HEROISM -> "spell51";
            case SPELL_SPIRIT_RESSURECTION -> "spell55";
            case SPELL_MIND_PROTECTION_FROM_MIND -> "spell58";
            case SPELL_BODY_PROTECTION_FROM_BODY -> "spell69";
            case SPELL_BODY_REGENERATION -> "spell71";
            case SPELL_BODY_HAMMERHANDS -> "spell73";
            case SPELL_BODY_PROTECTION_FROM_MAGIC -> "spell75";
            default -> null;
        };
        if (iconName == null) {
            pBuffAnim.bRender = 0;
            return;
        }

        pBuffAnim.uSpellIconID = pIconsFrameTable.animationId(iconName);
        if (pBuffAnim.bRender != 0)
            pBuffAnim.uSpellAnimTime = pIconsFrameTable.animationLength(pBuffAnim.uSpellIconID);
    }

    public void resetPlayerBuffAnims() {
        for (int i = 0; i < pCharacterBuffs.length; i++)
            pCharacterBuffs[i] = new PlayerBuffAnim();
    }

    public void SetPartyBuffAnim(SpellId uSpellID) {
        for (int i = 0; i < pParty.pCharacters.length; i++)
            SetPlayerBuffAnim(uSpellID, i);
    }

    //----- (004A8BDF) --------------------------------------------------------
    public void FadeScreen__like_Turn_Undead_and_mb_Armageddon(Color uDiffuseColor, Duration uFadeTime) {
        this.uFadeTime = uFadeTime;
        this.uFadeLength = uFadeTime;
        this.uFadeColor = uDiffuseColor;
    }

    //----- (004A8BFC) --------------------------------------------------------
    public void _4A8BFC_prismatic_light() { // for SPELL_LIGHT_PRISMATIC_LIGHT
        uAnimLength = pSpriteFrameTable.pSpriteSFrames.get(pSpriteFrameTable.FastFindSprite("spell84")).animationLength;
    }

    //----- (004A8C27) --------------------------------------------------------
    public void RenderSpecialEffects() {
        if (uNumProjectiles != 0) {
            DrawProjectiles();
            uNumProjectiles = 0;
        }

        field_204 = 0;
        if (uFadeTime.ticks() > 0) {
            double fadeProgress = (double) uFadeTime.ticks() / (double) uFadeLength.ticks();
            double fadeAmount = 1.0 - fadeProgress * fadeProgress;
            if (fadeAmount > 0.9)
                fadeAmount = 1.0 - (fadeAmount - 0.9) * 10.0;
            render.ScreenFade(uFadeColor, (float) fadeAmount);
            uFadeTime = uFadeTime.minus(gameTimer.dt());
        }

        if (uAnimLength.ticks() > 0) {
            // prismatic light
            int spriteId = pSpriteFrameTable.FastFindSprite("spell84");
            Duration animElapsed = pSpriteFrameTable.pSpriteSFrames.get(spriteId).animationLength.minus(uAnimLength);
            SpriteFrame prismaticFrame = pSpriteFrameTable.GetFrame(spriteId, animElapsed);
            uAnimLength = uAnimLength.minus(gameTimer.dt());

            render.DrawSpecialEffectsQuad(prismaticFrame.sprites[0], prismaticFrame.paletteId);
        }
    }

    //----- (004A902A) --------------------------------------------------------
    public void DrawPlayerBuffAnims() {
        for (int i = 0; i < 4; ++i) {
            PlayerBuffAnim buff = pCharacterBuffs[i];
            if (buff.bRender == 0)
                continue;

            buff.uSpellAnimTimeElapsed = buff.uSpellAnimTimeElapsed.plus(gameTimer.dt());
            if (buff.uSpellAnimTimeElapsed.compareTo(buff.uSpellAnimTime) >= 0) {
                buff.bRender = 0;
                continue;
            }

            GraphicsImage icon = pIconsFrameTable.animationFrame(buff.uSpellIconID, buff.uSpellAnimTimeElapsed);
            render.DrawQuad2D(icon, new Vec2i(pPlayerPortraitsXCoords_For_PlayerBuffAnimsDrawing[i], 385));
        }
    }

    //----- (004A90A0) --------------------------------------------------------
    public void loadEffectBitmaps() {
        effpar01 = assets.getBitmap("effpar01");
        effpar02 = assets.getBitmap("effpar02");
        effpar03 = assets.getBitmap("effpar03");
    }

    private static Color ModulateColor(Color diffuse, float multiplier) {
        return new Color(modulate(diffuse.r(), multiplier), modulate(diffuse.g(), multiplier),
                modulate(diffuse.b(), multiplier), modulate(diffuse.a(), multiplier));
    }

    private static int modulate(int channel, float multiplier) {
        return Math.clamp((int) Math.floor(multiplier * channel + 0.5f), 0, 255);
    }

    /**
     * Clips a projectile to the camera's view plane.
     *
     * @param p                         The two endpoints, their view positions are modified in place.
     * @return                          False if the projectile is completely behind the view plane.
     */
    //----- (0042620A) --------------------------------------------------------
    static boolean ClipProjectileToViewPlane(RenderVertexSoft[] p) { // maybe near clipping on projectiles
        float viewPlane = pCamera3D.ViewPlaneDistPixels;
        boolean pBehind = p[0].vWorldViewPosition.x() < viewPlane;
        boolean pInFront = viewPlane < p[1].vWorldViewPosition.x();
        // TODO(mcgreentn): should we use an epsilon here?
        boolean pOnPlane = viewPlane == p[1].vWorldViewPosition.x();

        if (pBehind || !(pInFront || pOnPlane)) {
            if (pBehind && !(pInFront || pOnPlane))
                return false;
            if (pInFront || pOnPlane) {
                moveToViewPlane(p[1], p[0], viewPlane);
            } else {
                moveToViewPlane(p[0], p[1], viewPlane);
            }
        }
        return true;
    }

    private static void moveToViewPlane(RenderVertexSoft vertex, RenderVertexSoft other, float viewPlane) {
        Vec3f from = vertex.vWorldViewPosition;
        Vec3f to = other.vWorldViewPosition;
        float invDeltaX = 1.0f / (to.x() - from.x());
        float deltaY = (to.y() - from.y()) * invDeltaX;
        float deltaZ = (to.z() - from.z()) * invDeltaX;
        float deltaXToPlane = viewPlane - from.x();
        vertex.vWorldViewPosition = new Vec3f(deltaXToPlane + from.x(), deltaY * deltaXToPlane + from.y(),
                deltaXToPlane * deltaZ + from.z());
    }
}

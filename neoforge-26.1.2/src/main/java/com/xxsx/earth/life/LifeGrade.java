package com.xxsx.earth.life;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import java.util.Locale;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Standalone pharmaceutical/culture quality grade wire-compatible with earth_lore Grade
 * ("CRUDE".."HEIRLOOM" / "crude".."heirloom") so earth_life_sciences runs cleanly without earth_lore.
 */
public enum LifeGrade {
    CRUDE("crude"),
    COMMON("common"),
    FINE("fine"),
    MASTERWORK("masterwork"),
    HEIRLOOM("heirloom");

    public static final Codec<LifeGrade> CODEC = Codec.STRING.xmap(LifeGrade::fromId, LifeGrade::name);
    public static final StreamCodec<ByteBuf, LifeGrade> STREAM_CODEC =
            ByteBufCodecs.STRING_UTF8.map(LifeGrade::fromId, LifeGrade::name);

    private final String id;

    LifeGrade(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    public LifeGrade min(LifeGrade other) {
        if (other == null) {
            return this;
        }
        return this.ordinal() <= other.ordinal() ? this : other;
    }

    public static LifeGrade fromId(String raw) {
        if (raw == null || raw.isBlank()) {
            return COMMON;
        }
        String norm = raw.trim().toLowerCase(Locale.ROOT);
        for (LifeGrade g : values()) {
            if (g.id.equals(norm) || g.name().toLowerCase(Locale.ROOT).equals(norm)) {
                return g;
            }
        }
        return COMMON;
    }
}

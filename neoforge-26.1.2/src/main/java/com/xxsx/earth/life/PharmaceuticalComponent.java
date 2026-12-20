package com.xxsx.earth.life;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Pharmaceutical batch & dosage form metadata owned by earth_life_sciences.
 */
public record PharmaceuticalComponent(
        int schemaVersion,
        String drugSlug,
        LifeGrade grade,
        double purity,
        int doseMg,
        Form form,
        String batchCode,
        String storageRule
) {
    public enum Form {
        TABLET("tablet"),
        INJECTION("injection"),
        CAPSULE("capsule"),
        OINTMENT("ointment"),
        SYRUP("syrup"),
        SOLUTION("solution");

        public static final Codec<Form> CODEC = Codec.STRING.xmap(Form::fromId, Form::id);
        public static final StreamCodec<ByteBuf, Form> STREAM_CODEC = ByteBufCodecs.STRING_UTF8.map(Form::fromId, Form::id);

        private final String id;

        Form(String id) {
            this.id = id;
        }

        public String id() {
            return id;
        }

        public static Form fromId(String id) {
            if (id == null) return TABLET;
            for (Form f : values()) {
                if (f.id.equalsIgnoreCase(id) || f.name().equalsIgnoreCase(id)) return f;
            }
            return TABLET;
        }
    }

    private static final Codec<LifeGrade> LORE_GRADE_CODEC = Codec.STRING.xmap(PharmaceuticalComponent::parseGrade, LifeGrade::name);

    private static LifeGrade parseGrade(String raw) {
        if (raw == null) return LifeGrade.COMMON;
        for (LifeGrade g : LifeGrade.values()) {
            if (g.name().equalsIgnoreCase(raw)) return g;
        }
        return LifeGrade.COMMON;
    }

    public static final Codec<PharmaceuticalComponent> CODEC = RecordCodecBuilder.create(inst -> inst.group(
            Codec.INT.optionalFieldOf("schema_version", 1).forGetter(PharmaceuticalComponent::schemaVersion),
            Codec.STRING.fieldOf("drug_slug").forGetter(PharmaceuticalComponent::drugSlug),
            LORE_GRADE_CODEC.optionalFieldOf("grade", LifeGrade.COMMON).forGetter(PharmaceuticalComponent::grade),
            Codec.DOUBLE.optionalFieldOf("purity", 0.90D).forGetter(PharmaceuticalComponent::purity),
            Codec.INT.optionalFieldOf("dose_mg", 100).forGetter(PharmaceuticalComponent::doseMg),
            Form.CODEC.optionalFieldOf("form", Form.TABLET).forGetter(PharmaceuticalComponent::form),
            Codec.STRING.optionalFieldOf("batch_code", "").forGetter(PharmaceuticalComponent::batchCode),
            Codec.STRING.optionalFieldOf("storage_rule", "cool_dry").forGetter(PharmaceuticalComponent::storageRule)
    ).apply(inst, PharmaceuticalComponent::new));

    public static final StreamCodec<ByteBuf, PharmaceuticalComponent> STREAM_CODEC = StreamCodec.of(
            (buf, val) -> {
                ByteBufCodecs.VAR_INT.encode(buf, val.schemaVersion());
                ByteBufCodecs.STRING_UTF8.encode(buf, val.drugSlug() == null ? "" : val.drugSlug());
                ByteBufCodecs.STRING_UTF8.encode(buf, (val.grade() == null ? LifeGrade.COMMON : val.grade()).name());
                ByteBufCodecs.DOUBLE.encode(buf, val.purity());
                ByteBufCodecs.VAR_INT.encode(buf, val.doseMg());
                Form.STREAM_CODEC.encode(buf, val.form() == null ? Form.TABLET : val.form());
                ByteBufCodecs.STRING_UTF8.encode(buf, val.batchCode() == null ? "" : val.batchCode());
                ByteBufCodecs.STRING_UTF8.encode(buf, val.storageRule() == null ? "" : val.storageRule());
            },
            buf -> new PharmaceuticalComponent(
                    ByteBufCodecs.VAR_INT.decode(buf),
                    ByteBufCodecs.STRING_UTF8.decode(buf),
                    parseGrade(ByteBufCodecs.STRING_UTF8.decode(buf)),
                    ByteBufCodecs.DOUBLE.decode(buf),
                    ByteBufCodecs.VAR_INT.decode(buf),
                    Form.STREAM_CODEC.decode(buf),
                    ByteBufCodecs.STRING_UTF8.decode(buf),
                    ByteBufCodecs.STRING_UTF8.decode(buf)
            )
    );
}

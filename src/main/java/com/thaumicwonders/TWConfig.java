package com.thaumicwonders;

import java.util.Locale;
import java.util.Optional;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The group switches in thaumaturgicwonders-common.toml. It is a startup config, read before anything registers, so
 * every switch holds for the whole run and a change needs a restart.
 */
public final class TWConfig {
    public static final String FILE = "thaumaturgicwonders-common.toml";
    public static final ModConfigSpec SPEC;

    private static final ModConfigSpec.BooleanValue ALCHEMY;
    private static final ModConfigSpec.BooleanValue DEVICES;
    private static final ModConfigSpec.BooleanValue PRIMORDIAL;
    private static final ModConfigSpec.BooleanValue GEAR;
    private static final ModConfigSpec.BooleanValue ELDRITCH;
    private static final ModConfigSpec.BooleanValue JEI;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        b.comment("Content groups. Read once when the game starts, so a change needs a restart.",
                "A switched-off group registers no blocks, items, entities or block entities and runs none of its code.",
                "Its recipes, research, loot tables and data map entries are left out too, and so is anything from",
                "another group that needs one of its items.",
                "A server and every player joining it need the same switches.",
                "Device fuels, loot, portal encounters, diviner targets and the Void Fortress set bonus and damage",
                "ratios are datapack JSON, so datapacks control those and they have no switch here.",
                "Base gear stats are read from the mod's own files when the game starts.")
                .push("features");
        ALCHEMY = b.comment("Alchemy: Eternal Brazier, Creative Essentia Jar, Hexamite, Flux Capacitor, Flux Distiller,",
                        "Disjunction Cloth, Panacea, Lethe Water, Alkahest Vat, quicksilver and mystic gardening seeds.")
                .define("alchemy", true);
        DEVICES = b.comment("Devices: Dimensional Ripper, Inspiration and Madness Engines, Meteorb, Meaty Orb, Ore Diviner,",
                        "Structure Diviner, Void Beacon and Timewinder.")
                .define("devices", true);
        PRIMORDIAL = b.comment("Primordial: Catalyzation Chamber and catalyst stones, Eldritch Clusters, Primordial Accelerator,",
                        "Primordial Accretion Chamber and Coalescence Matrix. Needs alchemy on, since both chambers are",
                        "filled with quicksilver; with alchemy off this group is off too.",
                        "The Coalescence Matrix also needs eldritch on, since it summons the Avatar of Corruption.")
                .define("primordial", true);
        GEAR = b.comment("Gear: Primal Destroyer, Flying Carpet, Void Fortress armor, Night-Vision Goggles, Cleansing Charm,",
                        "Bow of Bone and Primal Arrows.")
                .define("gear", true);
        ELDRITCH = b.comment("Eldritch: Portal Anchor, Portal Generator, the Void Portal and the Avatar of Corruption.")
                .define("eldritch", true);
        b.pop();
        b.comment("Support for other mods. Each one only loads when that mod is installed.").push("compat");
        JEI = b.comment("JEI: the Catalyzation Chamber recipe page and the information pages.")
                .define("jei", true);
        b.pop();
        SPEC = b.build();
    }

    private TWConfig() {
    }

    /** A switch, by the name the {@code thaumaturgicwonders:feature} data condition uses. */
    public enum Group {
        ALCHEMY("alchemy"),
        DEVICES("devices"),
        PRIMORDIAL("primordial"),
        GEAR("gear"),
        ELDRITCH("eldritch"),
        JEI("jei");

        private final String key;

        Group(String key) {
            this.key = key;
        }

        public String key() {
            return this.key;
        }

        private ModConfigSpec.BooleanValue value() {
            return switch (this) {
                case ALCHEMY -> TWConfig.ALCHEMY;
                case DEVICES -> TWConfig.DEVICES;
                case PRIMORDIAL -> TWConfig.PRIMORDIAL;
                case GEAR -> TWConfig.GEAR;
                case ELDRITCH -> TWConfig.ELDRITCH;
                case JEI -> TWConfig.JEI;
            };
        }

        /** Whether the group is on. Falls back to the default (on) if the file has not been read. */
        public boolean on() {
            if (this == PRIMORDIAL && !ALCHEMY.on()) {
                return false;
            }
            ModConfigSpec.BooleanValue value = this.value();
            try {
                return value.get();
            } catch (IllegalStateException notLoaded) {
                return value.getDefault();
            }
        }

        public static Optional<Group> byKey(String key) {
            String k = key.toLowerCase(Locale.ROOT);
            for (Group g : values()) {
                if (g.key.equals(k)) {
                    return Optional.of(g);
                }
            }
            return Optional.empty();
        }
    }
}

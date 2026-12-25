package ru.primahud;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class HudConfig {
    public enum Format { CURRENT_MAX, CURRENT, PERCENT }
    public enum Label { ON_CHANGE, ALWAYS, NEVER }
    public enum Anchor { HOTBAR_RIGHT, HOTBAR_LEFT, TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT }

    private record Spec(String name, int x, int y, int width, int height, int segments, String color, String track) {}

    /** Настройки одной полосы. */
    public static final class Bar {
        ModConfigSpec.BooleanValue show;
        ModConfigSpec.BooleanValue numbers;
        ModConfigSpec.IntValue x;
        ModConfigSpec.IntValue y;
        ModConfigSpec.IntValue width;
        ModConfigSpec.IntValue height;
        ModConfigSpec.IntValue segments;
        ModConfigSpec.DoubleValue numberScale;
        ModConfigSpec.ConfigValue<String> color;
        ModConfigSpec.ConfigValue<String> track;
    }

    public static final Bar health;
    public static final Bar armor;
    public static final Bar food;
    public static final Bar water;
    public static final Bar air;
    public static final Bar experience;
    public static final Bar mount;
    public static final Bar jump;

    public static final ModConfigSpec.BooleanValue enabled;
    public static final ModConfigSpec.DoubleValue scale;
    public static final ModConfigSpec.IntValue offsetX;
    public static final ModConfigSpec.IntValue offsetY;
    public static final ModConfigSpec.EnumValue<Format> format;
    public static final ModConfigSpec.DoubleValue healthMultiplier;
    public static final ModConfigSpec.ConfigValue<String> textColor;
    public static final ModConfigSpec.ConfigValue<String> poisonColor;
    public static final ModConfigSpec.ConfigValue<String> witherColor;
    public static final ModConfigSpec.ConfigValue<String> frozenColor;
    public static final ModConfigSpec.ConfigValue<String> absorptionColor;
    public static final ModConfigSpec.ConfigValue<String> hungerColor;

    public static final ModConfigSpec.BooleanValue levelShow;
    public static final ModConfigSpec.IntValue levelX;
    public static final ModConfigSpec.IntValue levelY;
    public static final ModConfigSpec.DoubleValue levelScale;
    public static final ModConfigSpec.ConfigValue<String> levelColor;

    public static final ModConfigSpec.BooleanValue thermometerShow;
    public static final ModConfigSpec.BooleanValue thermometerLabel;
    public static final ModConfigSpec.EnumValue<Anchor> thermometerAnchor;
    public static final ModConfigSpec.IntValue thermometerX;
    public static final ModConfigSpec.IntValue thermometerY;
    public static final ModConfigSpec.DoubleValue thermometerScale;
    public static final ModConfigSpec.ConfigValue<String> icy;
    public static final ModConfigSpec.ConfigValue<String> cold;
    public static final ModConfigSpec.ConfigValue<String> neutral;
    public static final ModConfigSpec.ConfigValue<String> warm;
    public static final ModConfigSpec.ConfigValue<String> hot;

    public static final ModConfigSpec.BooleanValue seasonShow;
    public static final ModConfigSpec.EnumValue<Anchor> seasonAnchor;
    public static final ModConfigSpec.IntValue seasonX;
    public static final ModConfigSpec.IntValue seasonY;
    public static final ModConfigSpec.DoubleValue seasonScale;
    public static final ModConfigSpec.DoubleValue seasonOpacity;
    public static final ModConfigSpec.EnumValue<Label> seasonLabel;
    public static final ModConfigSpec.BooleanValue seasonDetailed;
    public static final ModConfigSpec.ConfigValue<String> seasonColor;

    public static final ModConfigSpec SPEC;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        b.push("general");
        enabled = b.define("enabled", true);
        scale = b.defineInRange("scale", 1.0, 0.5, 3.0);
        offsetX = b.defineInRange("offsetX", 0, -4000, 4000);
        offsetY = b.defineInRange("offsetY", 0, -4000, 4000);
        format = b.defineEnum("format", Format.CURRENT_MAX);
        healthMultiplier = b.defineInRange("healthMultiplier", 1.0, 1.0, 100.0);
        textColor = color(b, "textColor", "#FFFFFF");
        poisonColor = color(b, "poisonColor", "#8DA83A");
        witherColor = color(b, "witherColor", "#57505E");
        frozenColor = color(b, "frozenColor", "#8FD3F4");
        absorptionColor = color(b, "absorptionColor", "#F5C451");
        hungerColor = color(b, "hungerColor", "#8E9B45");
        b.pop();

        Spec[] specs = {
            new Spec("health", -91, -38, 88, 7, 9, "#FF2A38", "#3A2426"),
            new Spec("armor", -91, -46, 88, 7, 8, "#C8D2E0", "#333336"),
            new Spec("hunger", 3, -38, 88, 7, 8, "#C9813A", "#333336"),
            new Spec("thirst", 3, -46, 88, 7, 8, "#2A8CFF", "#333336"),
            new Spec("air", 3, -54, 88, 7, 8, "#7FE0F0", "#333336"),
            new Spec("experience", -91, -30, 182, 7, 15, "#62C828", "#333336"),
            new Spec("mount", 3, -54, 88, 7, 8, "#E0663A", "#3A2A26"),
            new Spec("jump", -91, -30, 182, 7, 15, "#F2D24B", "#333336")
        };
        Bar[] bars = new Bar[specs.length];
        for (int i = 0; i < specs.length; i++) {
            bars[i] = bar(b, specs[i]);
        }
        health = bars[0];
        armor = bars[1];
        food = bars[2];
        water = bars[3];
        air = bars[4];
        experience = bars[5];
        mount = bars[6];
        jump = bars[7];

        b.push("level");
        levelShow = b.define("show", true);
        levelX = b.defineInRange("x", 0, -4000, 4000);
        levelY = b.defineInRange("y", -30, -4000, 4000);
        levelScale = b.defineInRange("size", 1.0, 0.5, 3.0);
        levelColor = color(b, "color", "#66CC22");
        b.pop();

        b.push("thermometer");
        thermometerShow = b.define("show", true);
        thermometerLabel = b.define("label", true);
        thermometerAnchor = b.defineEnum("anchor", Anchor.HOTBAR_LEFT);
        thermometerX = b.defineInRange("x", -5, -4000, 4000);
        thermometerY = b.defineInRange("y", 0, -4000, 4000);
        thermometerScale = b.defineInRange("size", 1.0, 0.5, 3.0);
        icy = color(b, "icy", "#2F6BFF");
        cold = color(b, "cold", "#4FB8FF");
        neutral = color(b, "neutral", "#E8141C");
        warm = color(b, "warm", "#FF5A1A");
        hot = color(b, "hot", "#FF2A10");
        b.pop();
        b.push("season");
        seasonShow = b.define("show", true);
        seasonAnchor = b.defineEnum("anchor", Anchor.TOP_LEFT);
        seasonX = b.defineInRange("x", 116, -4000, 4000);
        seasonY = b.defineInRange("y", 220, -4000, 4000);
        seasonScale = b.defineInRange("size", 1.0, 0.5, 4.0);
        seasonOpacity = b.defineInRange("opacity", 0.8, 0.2, 1.0);
        seasonLabel = b.defineEnum("labelMode", Label.NEVER);
        seasonDetailed = b.define("detailed", true);
        seasonColor = color(b, "labelColor", "#FFFFFF");
        b.pop();
        SPEC = b.build();
    }

    private static Bar bar(ModConfigSpec.Builder b, Spec s) {
        Bar bar = new Bar();
        b.push(s.name());
        bar.show = b.define("show", true);
        bar.x = b.defineInRange("x", s.x(), -4000, 4000);
        bar.y = b.defineInRange("y", s.y(), -4000, 4000);
        bar.width = b.defineInRange("width", s.width(), 16, 400);
        bar.height = b.defineInRange("height", s.height(), 5, 32);
        bar.segments = b.defineInRange("segments", s.segments(), 1, 40);
        bar.color = color(b, "color", s.color());
        bar.track = color(b, "track", s.track());
        bar.numbers = b.define("numbers", s.name().equals("health"));
        bar.numberScale = b.defineInRange("numberScale", 0.75, 0.25, 2.0);
        b.pop();
        return bar;
    }

    private static ModConfigSpec.ConfigValue<String> color(ModConfigSpec.Builder b, String name, String value) {
        return b.define(name, value, o -> o instanceof String s && s.matches("#[0-9a-fA-F]{6}"));
    }

    public static int rgb(ModConfigSpec.ConfigValue<String> value) {
        return 0xFF000000 | Integer.parseInt(value.get().substring(1), 16);
    }

    private HudConfig() {}
}

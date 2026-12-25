package ru.primahud;

import java.util.Set;
import net.minecraft.client.DeltaTracker;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

public final class HudRenderer {
    private static final Set<ResourceLocation> REPLACED = Set.of(
            VanillaGuiLayers.PLAYER_HEALTH, VanillaGuiLayers.ARMOR_LEVEL,
            VanillaGuiLayers.FOOD_LEVEL, VanillaGuiLayers.AIR_LEVEL,
            VanillaGuiLayers.EXPERIENCE_BAR, VanillaGuiLayers.EXPERIENCE_LEVEL);

    /** «След» полученного урона, который плавно догоняет реальное здоровье. */
    private static float trail = 1f;

    static void register(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.HOTBAR,
                ResourceLocation.fromNamespaceAndPath(PrimaHud.ID, "hud"), HudRenderer::render);
    }

    static void hideVanilla(RenderGuiLayerEvent.Pre event) {
        if (!HudConfig.enabled.get()) {
            return;
        }
        ResourceLocation name = event.getName();
        if (REPLACED.contains(name)
                || HudConfig.mount.show.get() && name.equals(VanillaGuiLayers.VEHICLE_HEALTH)
                || HudConfig.jump.show.get() && name.equals(VanillaGuiLayers.JUMP_METER)) {
            event.setCanceled(true);
        }
    }

    private static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (!HudConfig.enabled.get() || mc.options.hideGui) {
            return;
        }
        // время года видно и в творческом режиме
        if (HudConfig.seasonShow.get() && ModList.get().isLoaded("sereneseasons")
                && !mc.getDebugOverlay().showDebugScreen() && mc.getCameraEntity() instanceof Player viewer) {
            drawSeason(g, viewer);
        }
        // транспорт виден и в творческом режиме, как в обычной игре
        LocalPlayer rider = mc.player;
        boolean mounted = rider != null && mc.getCameraEntity() == rider && mount(rider) != null;
        if (rider != null && mc.gameMode != null && mc.getCameraEntity() == rider) {
            drawRiding(g, rider, mc.gameMode.canHurtPlayer());
        }
        if (mc.gameMode == null
                || !mc.gameMode.canHurtPlayer() || !(mc.getCameraEntity() instanceof Player player)) {
            return;
        }
        boolean tan = ModList.get().isLoaded("toughasnails");
        int cx = g.guiWidth() / 2;
        int h = g.guiHeight();
        float scale = HudConfig.scale.get().floatValue();

        g.pose().pushPose();
        g.pose().translate(cx + HudConfig.offsetX.get(), h + HudConfig.offsetY.get(), 0);
        g.pose().scale(scale, scale, 1);
        // Дальше координаты от центра нижнего края экрана.
        drawHealth(g, player, delta);
        drawStats(g, player, tan);
        if (player == mc.player && !jumpBarVisible(mc.player)) {
            drawExperience(g, mc);
        }
        g.pose().popPose();

        // Название предмета и здоровье транспорта рисуются выше нашей панели.
        mc.gui.leftHeight = mc.gui.rightHeight = Math.max(39, Mth.ceil((mounted ? 63 : 55) * scale) - HudConfig.offsetY.get());

        if (tan && HudConfig.thermometerShow.get()) {
            int level = TanCompat.temperature(player);
            if (level >= 0) {
                drawTemperature(g, player, level);
            }
        }
    }

    /** Рисует текстуры мода с тонировкой. */
    private static Painter.Sprite sprites(GuiGraphics g) {
        return (name, x, y, w, h, u, v, uw, vh, tw, th, argb) -> {
            g.setColor((argb >> 16 & 0xFF) / 255f, (argb >> 8 & 0xFF) / 255f, (argb & 0xFF) / 255f, 1f);
            g.blit(ResourceLocation.fromNamespaceAndPath(PrimaHud.ID, "textures/gui/" + name + ".png"),
                    x, y, w, h, (float) u, (float) v, uw, vh, tw, th);
            g.setColor(1f, 1f, 1f, 1f);
        };
    }

    /** background = false дорисовывает только заполнение поверх уже нарисованной полосы. */
    private static void bar(GuiGraphics g, HudConfig.Bar bar, float ratio, int color, boolean background) {
        g.pose().pushPose();
        g.pose().translate(bar.x.get(), bar.y.get(), 0);
        g.pose().scale(0.5f, 0.5f, 1);
        Painter.Sprite sprite = sprites(g);
        if (background) {
            Painter.frame(sprite, bar.width.get() * 2, bar.height.get() * 2, HudConfig.rgb(bar.track));
        }
        Painter.fill(sprite, bar.width.get() * 2, bar.height.get() * 2, ratio, bar.segments.get(), color);
        g.pose().popPose();
    }

    private static void label(GuiGraphics g, HudConfig.Bar bar, float current, float max) {
        if (bar.numbers.get()) {
            float size = bar.numberScale.get().floatValue();
            outlined(g, number(current, max), bar.x.get() + bar.width.get() / 2,
                    bar.y.get() + Math.round((bar.height.get() - 7 * size) / 2), size,
                    HudConfig.rgb(HudConfig.textColor));
        }
    }

    private static void meter(GuiGraphics g, HudConfig.Bar bar, float current, float max) {
        if (bar.show.get()) {
            bar(g, bar, current / max, HudConfig.rgb(bar.color), true);
            label(g, bar, current, max);
        }
    }

    private static void drawHealth(GuiGraphics g, Player player, DeltaTracker delta) {
        HudConfig.Bar bar = HudConfig.health;
        if (!bar.show.get()) {
            return;
        }
        float health = player.getHealth();
        float max = Math.max(1f, player.getMaxHealth());
        float ratio = Mth.clamp(health / max, 0f, 1f);
        trail = ratio >= trail ? ratio : Math.max(ratio, trail - 0.02f * delta.getRealtimeDeltaTicks());

        int color = HudConfig.rgb(player.hasEffect(MobEffects.WITHER) ? HudConfig.witherColor
                : player.hasEffect(MobEffects.POISON) ? HudConfig.poisonColor
                : player.isFullyFrozen() ? HudConfig.frozenColor : bar.color);
        if (ratio < 0.25f && player.tickCount / 8 % 2 == 0) {
            color = Painter.mix(color, 0xFFFFFFFF, 0.3f);
        }
        // сначала «след» урона, поверх него текущее здоровье
        if (trail > ratio) {
            bar(g, bar, trail, Painter.mix(color, 0xFFFFFFFF, 0.55f), true);
            bar(g, bar, ratio, color, false);
        } else {
            bar(g, bar, ratio, color, true);
        }
        float absorb = player.getAbsorptionAmount();
        if (absorb > 0) {
            int y = bar.y.get() + bar.height.get() - 1;
            int length = Math.round((bar.width.get() - 6) * Math.min(1f, absorb / max));
            g.fill(bar.x.get() + 3, y - 1, bar.x.get() + 3 + length, y, HudConfig.rgb(HudConfig.absorptionColor));
        }
        float m = HudConfig.healthMultiplier.get().floatValue();
        label(g, bar, (health + absorb) * m, max * m);
    }

    private static void drawStats(GuiGraphics g, Player player, boolean tan) {
        int armor = player.getArmorValue();
        if (armor > 0) {
            meter(g, HudConfig.armor, armor, 20);
        }
        HudConfig.Bar food = HudConfig.food;
        if (food.show.get()) {
            int level = player.getFoodData().getFoodLevel();
            bar(g, food, level / 20f, HudConfig.rgb(
                    player.hasEffect(MobEffects.HUNGER) ? HudConfig.hungerColor : food.color), true);
            label(g, food, level, 20);
        }
        int thirst = tan ? TanCompat.thirst(player) : -1;
        if (thirst >= 0) {
            meter(g, HudConfig.water, thirst, 20);
        }
        int air = player.getAirSupply();
        int maxAir = player.getMaxAirSupply();
        if (air < maxAir || player.isEyeInFluid(FluidTags.WATER)) {
            // без полосы жажды воздух опускается на её место
            g.pose().pushPose();
            boolean riding = HudConfig.mount.show.get() && mount(player) != null;
            g.pose().translate(0, (thirst >= 0 ? 0 : 8) - (riding ? 8 : 0), 0);
            meter(g, HudConfig.air, Math.max(0, air), maxAir);
            g.pose().popPose();
        }
    }

    /** Живое средство передвижения (лошадь, свинья, верблюд и т. п.) или null. */
    private static LivingEntity mount(Player player) {
        return player.getVehicle() instanceof LivingEntity living && living.showVehicleHealth() ? living : null;
    }

    /** Заменяет ли шкала прыжка полосу опыта прямо сейчас. */
    private static boolean jumpBarVisible(LocalPlayer player) {
        var jumping = player.jumpableVehicle();
        if (jumping == null) {
            return false;
        }
        // при отключённой своей шкале рисуется ванильная, и место под неё нужно освободить
        return !HudConfig.jump.show.get() || player.getJumpRidingScale() > 0 || jumping.getJumpCooldown() > 0;
    }

    private static void drawRiding(GuiGraphics g, LocalPlayer player, boolean survival) {
        float scale = HudConfig.scale.get().floatValue();
        g.pose().pushPose();
        g.pose().translate(g.guiWidth() / 2 + HudConfig.offsetX.get(), g.guiHeight() + HudConfig.offsetY.get(), 0);
        g.pose().scale(scale, scale, 1);

        LivingEntity mount = mount(player);
        if (mount != null && HudConfig.mount.show.get()) {
            boolean thirst = ModList.get().isLoaded("toughasnails") && TanCompat.thirst(player) >= 0;
            // без выживания полосы еды и воды скрыты, поэтому опускаемся в нижний ряд
            g.pose().pushPose();
            g.pose().translate(0, !survival ? 16 : thirst ? 0 : 8, 0);
            meter(g, HudConfig.mount, mount.getHealth(), Math.max(1f, mount.getMaxHealth()));
            g.pose().popPose();
        }

        var jumping = player.jumpableVehicle();
        // в выживании шкала заменяет опыт только во время прыжка или перезарядки
        if (jumping != null && HudConfig.jump.show.get() && (!survival || jumpBarVisible(player))) {
            HudConfig.Bar bar = HudConfig.jump;
            int cooldown = jumping.getJumpCooldown();
            bar(g, bar, cooldown > 0 ? 1f : player.getJumpRidingScale(),
                    cooldown > 0 ? 0xFF8A8A90 : HudConfig.rgb(bar.color), true);
            label(g, bar, player.getJumpRidingScale() * 100, 100);
        }
        g.pose().popPose();
    }

    private static void drawExperience(GuiGraphics g, Minecraft mc) {
        if (mc.gameMode == null || !mc.gameMode.hasExperience() || mc.player == null) {
            return;
        }
        meter(g, HudConfig.experience, mc.player.experienceProgress * 100, 100);
        if (HudConfig.levelShow.get() && mc.player.experienceLevel > 0) {
            outlined(g, Integer.toString(mc.player.experienceLevel), HudConfig.levelX.get(), HudConfig.levelY.get(),
                    HudConfig.levelScale.get().floatValue(), HudConfig.rgb(HudConfig.levelColor));
        }
    }

    private static void drawTemperature(GuiGraphics g, Player player, int level) {
        var colors = new int[] {
                HudConfig.rgb(HudConfig.icy), HudConfig.rgb(HudConfig.cold), HudConfig.rgb(HudConfig.neutral),
                HudConfig.rgb(HudConfig.warm), HudConfig.rgb(HudConfig.hot)};
        String[] keys = {"icy", "cold", "neutral", "warm", "hot"};
        float s = HudConfig.thermometerScale.get().floatValue();
        int pw = Math.round(7 * s);
        int ph = Math.round(16 * s);
        int labelSpace = HudConfig.thermometerLabel.get() ? Math.round(6 * s) : 0;
        int[] at = place(g, player, HudConfig.thermometerAnchor.get(), pw, ph + labelSpace);
        int x = at[0];
        int y = at[1];
        g.pose().pushPose();
        g.pose().translate(x + HudConfig.thermometerX.get(), y + HudConfig.thermometerY.get(), 0);
        g.pose().scale(s, s, 1);
        g.pose().pushPose();
        g.pose().scale(0.5f, 0.5f, 1);
        Painter.thermometer(sprites(g), level, colors[level]);
        g.pose().popPose();
        if (HudConfig.thermometerLabel.get()) {
            outlined(g, Component.translatable("primahud.temperature." + keys[level]).getString(),
                    4, 17, 0.5f, colors[level]);
        }
        g.pose().popPose();
    }

    /** Левый верхний угол элемента размером pw x ph для выбранной привязки. */
    private static int[] place(GuiGraphics g, Player player, HudConfig.Anchor anchor, int pw, int ph) {
        int w = g.guiWidth();
        int bottom = g.guiHeight() - 2 - ph;
        boolean offhand = !player.getOffhandItem().isEmpty();
        return switch (anchor) {
            case HOTBAR_LEFT -> new int[] {
                    w / 2 - 91 - 5 - pw - (offhand && player.getMainArm() == HumanoidArm.RIGHT ? 29 : 0), bottom};
            case HOTBAR_RIGHT -> new int[] {
                    w / 2 + 91 + 5 + (offhand && player.getMainArm() == HumanoidArm.LEFT ? 29 : 0), bottom};
            case TOP_LEFT -> new int[] {6, 6};
            case TOP_RIGHT -> new int[] {w - pw - 6, 6};
            case BOTTOM_LEFT -> new int[] {6, bottom};
            case BOTTOM_RIGHT -> new int[] {w - pw - 6, bottom};
        };
    }

    private static String lastSeason = "";
    private static long labelUntil;

    /** Маленький полупрозрачный значок; название по умолчанию видно только после смены сезона. */
    private static void drawSeason(GuiGraphics g, Player player) {
        SeasonCompat.Info info = SeasonCompat.current(player);
        if (info == null) {
            return;
        }
        String key = HudConfig.seasonDetailed.get() ? info.detailed() : info.season();
        long now = System.currentTimeMillis();
        if (!key.equals(lastSeason)) {
            lastSeason = key;
            labelUntil = now + 6000;
        }
        float size = HudConfig.seasonScale.get().floatValue();
        float opacity = HudConfig.seasonOpacity.get().floatValue();
        int side = Math.round(10 * size);
        HudConfig.Anchor anchor = HudConfig.seasonAnchor.get();
        int[] at = place(g, player, anchor, side, side);
        int x = at[0] + HudConfig.seasonX.get();
        int y = at[1] + HudConfig.seasonY.get();

        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(size * 0.5f, size * 0.5f, 1);
        RenderSystem.enableBlend();
        g.setColor(1f, 1f, 1f, opacity);
        g.blit(ResourceLocation.fromNamespaceAndPath(PrimaHud.ID, "textures/gui/season_" + info.icon() + ".png"),
                0, 0, 20, 20, 0f, 0f, 20, 20, 20, 20);
        g.setColor(1f, 1f, 1f, 1f);
        RenderSystem.disableBlend();
        g.pose().popPose();

        float fade = switch (HudConfig.seasonLabel.get()) {
            case ALWAYS -> 1f;
            case NEVER -> 0f;
            case ON_CHANGE -> Math.max(0f, Math.min(1f, (labelUntil - now) / 1000f));
        };
        int alpha = Math.round(255 * opacity * fade);
        if (alpha < 8) {
            return;
        }
        var font = Minecraft.getInstance().font;
        String text = Component.translatable("primahud.season." + key).getString();
        boolean toLeft = anchor == HudConfig.Anchor.TOP_RIGHT || anchor == HudConfig.Anchor.BOTTOM_RIGHT
                || anchor == HudConfig.Anchor.HOTBAR_LEFT;
        float textSize = 0.75f * size;
        g.pose().pushPose();
        g.pose().translate(toLeft ? x - 3 - font.width(text) * textSize : x + side + 3,
                y + (side - 7 * textSize) / 2, 0);
        g.pose().scale(textSize, textSize, 1);
        int rgb = HudConfig.rgb(HudConfig.seasonColor) & 0xFFFFFF;
        g.drawString(font, text, 0, 0, alpha << 24 | rgb, true);
        g.pose().popPose();
    }

    private static void outlined(GuiGraphics g, String text, int centerX, int y, float scale, int color) {
        var font = Minecraft.getInstance().font;
        g.pose().pushPose();
        g.pose().translate(centerX, y, 0);
        g.pose().scale(scale, scale, 1);
        int x = -font.width(text) / 2;
        g.drawString(font, text, x - 1, 0, 0xFF000000, false);
        g.drawString(font, text, x + 1, 0, 0xFF000000, false);
        g.drawString(font, text, x, -1, 0xFF000000, false);
        g.drawString(font, text, x, 1, 0xFF000000, false);
        g.drawString(font, text, x, 0, color, false);
        g.pose().popPose();
    }

    private static String number(float current, float max) {
        return switch (HudConfig.format.get()) {
            case CURRENT -> Integer.toString(Mth.ceil(current));
            case PERCENT -> Math.round(current * 100 / max) + "%";
            case CURRENT_MAX -> Mth.ceil(current) + "/" + Mth.ceil(max);
        };
    }

    private HudRenderer() {}
}

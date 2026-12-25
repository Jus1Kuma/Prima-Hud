package ru.primahud;

import net.minecraft.world.entity.player.Player;
import sereneseasons.api.season.ISeasonState;
import sereneseasons.api.season.SeasonHelper;
import sereneseasons.init.ModConfig;

/** Единственный класс, который обращается к Serene Seasons. Вызывать только если мод загружен. */
final class SeasonCompat {
    /** icon — имя значка, season и detailed — ключи названий. */
    record Info(String icon, String season, String detailed) {}

    /** @return null, если в этом измерении нет времён года */
    static Info current(Player player) {
        var level = player.level();
        if (!ModConfig.seasons.isDimensionWhitelisted(level.dimension())) {
            return null;
        }
        ISeasonState state = SeasonHelper.getSeasonState(level);
        if (SeasonHelper.usesTropicalSeasons(level.getBiome(player.blockPosition()))) {
            boolean wet = state.getTropicalSeason().name().endsWith("WET");
            String key = wet ? "wet" : "dry";
            return new Info(wet ? "spring" : "summer", key, key);
        }
        String season = state.getSeason().name().toLowerCase(java.util.Locale.ROOT);
        return new Info(season, season, state.getSubSeason().name().toLowerCase(java.util.Locale.ROOT));
    }
}

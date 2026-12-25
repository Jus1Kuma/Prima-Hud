package ru.primahud;

import net.minecraft.world.entity.player.Player;
import toughasnails.api.temperature.TemperatureHelper;
import toughasnails.api.thirst.ThirstHelper;

/** Единственный класс, который обращается к Tough As Nails. Вызывать только если мод загружен. */
final class TanCompat {
    /** @return жажда 0..20 или -1, если жажда отключена */
    static int thirst(Player player) {
        return ThirstHelper.isThirstEnabled() ? ThirstHelper.getThirst(player).getThirst() : -1;
    }

    /** @return 0 (ледяно) .. 4 (жарко) или -1, если температура отключена */
    static int temperature(Player player) {
        return TemperatureHelper.isTemperatureEnabled()
                ? TemperatureHelper.getTemperatureForPlayer(player).ordinal() : -1;
    }
}

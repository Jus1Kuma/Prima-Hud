package ru.primahud;

/** Сборка полос и термометра из текстур. Не зависит от Minecraft. Единицы — пиксели текстур (2 на пиксель интерфейса). */
final class Painter {
    interface Sprite {
        /** Рисует участок (u, v, uw, vh) текстуры размером tw x th в прямоугольник (x, y, w, h) с тонировкой. */
        void draw(String texture, int x, int y, int w, int h, int u, int v, int uw, int vh, int tw, int th, int argb);
    }

    /** Пустая полоса: закруглённые концы не растягиваются, тянется только середина. */
    static void frame(Sprite s, int w, int h, int track) {
        int cap = Math.min(12, w / 2);
        int tint = brighten(track);
        s.draw("frame", 0, 0, cap, h, 0, 0, cap, 14, 32, 14, tint);
        if (w > cap * 2) {
            s.draw("frame", cap, 0, w - cap * 2, h, 12, 0, 8, 14, 32, 14, tint);
        }
        s.draw("frame", w - cap, 0, cap, h, 32 - cap, 0, cap, 14, 32, 14, tint);
    }

    /** Секции заполнения с бликом, обрезанные по значению ratio. */
    static void fill(Sprite s, int w, int h, float ratio, int segments, int color) {
        int ix = 3;
        int iw = w - 6;
        int iy = Math.round(h * 3 / 14f);
        int ih = Math.max(1, Math.round(h * 8 / 14f));
        int end = ix + Math.round(iw * Math.max(0f, Math.min(1f, ratio)));
        for (int i = 0; i < segments; i++) {
            int x0 = ix + Math.round(iw * i / (float) segments);
            int x1 = ix + Math.round(iw * (i + 1) / (float) segments);
            int visible = Math.min(x1, end) - x0;
            if (visible <= 0) {
                break;
            }
            int tile = i == 0 ? 0 : i == segments - 1 ? 2 : 1;
            int source = Math.max(1, Math.round(16f * visible / (x1 - x0)));
            s.draw("fill", x0, iy, visible, ih, tile * 16, 0, source, 8, 48, 8, color);
            if (i == 0) {
                s.draw("glint", x0, iy, visible, ih, 0, 0, source, 8, 16, 8, 0xFFFFFFFF);
            }
        }
    }

    /** Термометр 14x32. level: 0..4. */
    static void thermometer(Sprite s, int level, int color) {
        int[] tops = {20, 17, 15, 13, 10};
        int top = tops[level];
        s.draw("thermometer", 0, 0, 14, 32, 0, 0, 14, 32, 14, 32, 0xFFFFFFFF);
        s.draw("mercury", 0, top, 14, 32 - top, 0, top, 14, 32 - top, 14, 32, color);
        s.draw("mercury_glint", 0, 0, 14, 32, 0, 0, 14, 32, 14, 32, 0xFFFFFFFF);
    }

    /** Текстура рамки имеет яркость дорожки 0.6, поэтому цвет настройки компенсируется. */
    private static int brighten(int color) {
        int result = 0xFF000000;
        for (int shift = 0; shift <= 16; shift += 8) {
            result |= Math.min(255, Math.round((color >> shift & 0xFF) / 0.6f)) << shift;
        }
        return result;
    }

    static int mix(int a, int b, float t) {
        int result = 0xFF000000;
        for (int shift = 0; shift <= 16; shift += 8) {
            int from = a >> shift & 0xFF;
            int to = b >> shift & 0xFF;
            result |= (int) (from + (to - from) * t) << shift;
        }
        return result;
    }

    private Painter() {}
}

package com.quickmine.client;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

import com.quickmine.BuildPiece;
import com.quickmine.Config;
import com.quickmine.Settings;

import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Menu opened with the tilde key. It only uses standard widgets, so it needs no custom rendering code. */
public class QuickMineScreen extends Screen {
    private static final int WIDTH = 200;
    private static final int ROW = 24;

    private CountSlider slider;

    public QuickMineScreen() {
        super(Component.translatable("quickmine.screen.title"));
    }

    @Override
    protected void init() {
        Settings s = ClientState.SETTINGS;
        int x = this.width / 2 - WIDTH / 2;
        int y = this.height / 2 - 105;

        addRenderableWidget(new StringWidget(x, y, WIDTH, 9, this.title, this.font));
        y += ROW;

        addRenderableWidget(toggle(x, y, "quickmine.vein_mining", () -> s.veinMining, v -> s.veinMining = v));
        y += ROW;

        addRenderableWidget(toggle(x, y, "quickmine.tree_chopping", () -> s.treeChopping, v -> s.treeChopping = v));
        y += ROW + 4;

        slider = new CountSlider(x, y, WIDTH, 20, s.maxBlocks);
        addRenderableWidget(slider);
        y += ROW;

        // Fine adjustment buttons: -10, -1, +1, +10
        int bw = 47;
        int[] deltas = {-10, -1, 1, 10};
        for (int i = 0; i < deltas.length; i++) {
            final int delta = deltas[i];
            String label = (delta > 0 ? "+" : "") + delta;
            addRenderableWidget(Button.builder(Component.literal(label), b -> slider.setCount(slider.count() + delta))
                    .bounds(x + i * (bw + 4), y, bw, 20).build());
        }
        y += ROW + 8;

        addRenderableWidget(toggle(x, y, "quickmine.fast_build", () -> s.fastBuild, v -> s.fastBuild = v));
        y += ROW;

        addRenderableWidget(Button.builder(pieceLabel(s), b -> {
            s.piece = Math.floorMod(s.piece + 1, BuildPiece.values().length);
            b.setMessage(pieceLabel(s));
        }).bounds(x, y, WIDTH, 20).build());
        y += ROW + 8;

        addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> onClose())
                .bounds(x, y, WIDTH, 20).build());
    }

    @Override
    public void onClose() {
        ClientState.sync();
        super.onClose();
    }

    private static Component pieceLabel(Settings s) {
        return Component.translatable("quickmine.piece")
                .append(": ")
                .append(Component.translatable(BuildPiece.byIndex(s.piece).translationKey()));
    }

    private static Component stateLabel(String key, boolean on) {
        return Component.translatable(key)
                .append(": ")
                .append(Component.translatable(on ? "quickmine.on" : "quickmine.off"));
    }

    private static Button toggle(int x, int y, String key, BooleanSupplier getter, Consumer<Boolean> setter) {
        return Button.builder(stateLabel(key, getter.getAsBoolean()), b -> {
            setter.accept(!getter.getAsBoolean());
            b.setMessage(stateLabel(key, getter.getAsBoolean()));
        }).bounds(x, y, WIDTH, 20).build();
    }

    /** Slider for the number of blocks broken per action (1 to {@link Settings#UI_MAX_BLOCKS}). */
    private static final class CountSlider extends AbstractSliderButton {
        private static int max() {
            return Math.min(Settings.UI_MAX_BLOCKS, Config.MAX_BLOCKS.get());
        }

        CountSlider(int x, int y, int width, int height, int count) {
            super(x, y, width, height, Component.empty(), toValue(count));
            updateMessage();
        }

        private static double toValue(int count) {
            int m = max();
            if (m <= 1) return 0.0;
            return (Math.max(1, Math.min(count, m)) - 1) / (double) (m - 1);
        }

        int count() {
            return 1 + (int) Math.round(this.value * (max() - 1));
        }

        void setCount(int count) {
            this.value = toValue(count);
            applyValue();
            updateMessage();
        }

        @Override
        protected void updateMessage() {
            setMessage(Component.translatable("quickmine.max_blocks", count()));
        }

        @Override
        protected void applyValue() {
            ClientState.SETTINGS.maxBlocks = count();
        }
    }
}

package com.draxer.parasitafilia.client;

import com.draxer.parasitafilia.ClientBridge;
import com.draxer.parasitafilia.Red;
import com.draxer.parasitafilia.Regulador;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/** Panel del Regulador de la colmena: una fila por ajuste con − / + (o Sí/No) y tres presets. */
public final class ReguladorScreen extends Screen {
    public ReguladorScreen() { super(Component.translatable("item.parasitafilia.regulador")); }

    public static void open() { SimbionteScreen.show(new ReguladorScreen()); }
    public static void refresh() { if (SimbionteScreen.current() instanceof ReguladorScreen) open(); }

    @Override protected void init() {
        boolean edit = ClientBridge.regCanEdit;
        int cx = width / 2, top = Math.max(6, height / 2 - 122);
        label(Component.translatable("item.parasitafilia.regulador").withStyle(ChatFormatting.DARK_AQUA, ChatFormatting.BOLD), cx, top);
        double[] v = ClientBridge.regValues;
        String state = v[Regulador.PAUSA] >= 0.5 ? "pausa" : ClientBridge.regDay < v[Regulador.GRACIA] ? "gracia" : "activa";
        label(Component.translatable("parasitafilia.regulador.state." + state, ClientBridge.regDay, (int) v[Regulador.GRACIA] - ClientBridge.regDay)
            .withStyle(state.equals("activa") ? ChatFormatting.RED : ChatFormatting.GREEN), cx, top + 12);
        int y = top + 28;
        for (int i = 0; i < Regulador.COUNT; i++, y += 21) {
            final int field = i;
            Component name = Component.translatable("parasitafilia.regulador." + Regulador.KEYS[i]);
            var nameW = new StringWidget(cx - 150, y + 5, 150, 10, name, font);
            nameW.setTooltip(Tooltip.create(Component.translatable("parasitafilia.regulador.desc." + Regulador.KEYS[i])));
            addRenderableWidget(nameW);
            double[] r = Regulador.RANGE[i];
            boolean toggle = r[1] == 1 && r[2] == 1;
            if (toggle) {
                var b = Button.builder(Component.translatable(v[i] >= 0.5 ? "gui.yes" : "gui.no"), x -> send(field, v[field] >= 0.5 ? 0 : 1))
                    .bounds(cx + 20, y, 110, 20).build();
                b.active = edit;
                addRenderableWidget(b);
            } else {
                var minus = Button.builder(Component.literal("−"), x -> send(field, v[field] - r[2])).bounds(cx + 20, y, 20, 20).build();
                var plus = Button.builder(Component.literal("+"), x -> send(field, v[field] + r[2])).bounds(cx + 110, y, 20, 20).build();
                minus.active = edit && v[i] > r[0];
                plus.active = edit && v[i] < r[1];
                addRenderableWidget(minus);
                addRenderableWidget(plus);
                label(Component.literal(format(i, v[i])).withStyle(ChatFormatting.WHITE), cx + 75, y + 5);
            }
        }
        y += 4;
        String[] presets = {"tranquila", "normal", "apocalipsis"};
        for (int p = 0; p < 3; p++) {
            final int preset = p;
            var b = Button.builder(Component.translatable("parasitafilia.regulador.preset." + presets[p]), x -> send(100 + preset, 0))
                .bounds(cx - 150 + p * 102, y, 96, 20).build();
            b.active = edit;
            addRenderableWidget(b);
        }
        y += 24;
        if (!edit) label(Component.translatable("parasitafilia.regulador.readonly").withStyle(ChatFormatting.GRAY), cx, y);
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> onClose()).bounds(cx - 50, y + (edit ? 0 : 12), 100, 20).build());
    }

    private static String format(int i, double v) {
        return switch (i) {
            case Regulador.GRACIA -> (int) v + " d";
            case Regulador.FOCOS -> String.valueOf((int) v);
            case Regulador.ZONA_SEGURA -> (int) v == 0 ? "—" : (int) v + " b";
            case Regulador.APARICION -> Math.round(v * 100) + " %";
            default -> "×" + (v == Math.floor(v) ? String.valueOf((int) v) : String.valueOf(v));
        };
    }

    private static void send(int field, double value) { ClientPacketDistributor.sendToServer(new Red.ReguladorCambio(field, value)); }

    private void label(Component text, int centerX, int y) {
        int w = font.width(text);
        addRenderableWidget(new StringWidget(centerX - w / 2, y, w, 10, text, font));
    }

    @Override public boolean isPauseScreen() { return false; }
}

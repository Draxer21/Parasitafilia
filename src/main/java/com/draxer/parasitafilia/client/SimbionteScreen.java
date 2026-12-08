package com.draxer.parasitafilia.client;

import com.draxer.parasitafilia.ClientBridge;
import com.draxer.parasitafilia.Red;
import com.draxer.parasitafilia.SimbionteArbol;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/**
 * Panel del simbionte: árbol de tres ramas (Depredador, Colmena, Adaptación). Clic en un nodo disponible lo desbloquea;
 * clic en una habilidad activa ya desbloqueada la elige para el Órgano (agachado + clic derecho).
 * Abajo, las ventajas y costes innatos de la simbiosis.
 */
public final class SimbionteScreen extends Screen {
    private static final String[] BRANCHES = {"depredador", "colmena", "adaptacion"};
    private static final ChatFormatting[] COLORS = {ChatFormatting.RED, ChatFormatting.LIGHT_PURPLE, ChatFormatting.GOLD};

    public SimbionteScreen() { super(Component.translatable("parasitafilia.symbiont.panel")); }

    // En 26.2 cambió cómo el cliente guarda la pantalla actual: la buscamos por tipo en vez de por nombre
    private static java.lang.reflect.Method setter, getter;
    private static java.lang.reflect.Field field;

    public static void open() { show(new SimbionteScreen()); }
    public static void refresh() { if (current() instanceof SimbionteScreen) open(); }

    private static Object holder() {
        var mc = Minecraft.getInstance();
        try {
            for (var m : Minecraft.class.getMethods())
                if (m.getParameterCount() == 1 && m.getParameterTypes()[0] == Screen.class && m.getName().toLowerCase().contains("screen")) return mc;
        } catch (Throwable ignored) {}
        return mc.gui;
    }

    private static void show(Screen screen) {
        try {
            Object h = holder();
            if (setter == null)
                for (var m : h.getClass().getMethods())
                    if (m.getParameterCount() == 1 && m.getParameterTypes()[0] == Screen.class && m.getName().toLowerCase().contains("screen")) { setter = m; break; }
            setter.invoke(h, screen);
        } catch (Throwable t) { com.mojang.logging.LogUtils.getLogger().error("[Parasitafilia render] no pude abrir el panel", t); }
    }

    private static Screen current() {
        try {
            Object h = holder();
            if (getter == null && field == null) {
                for (var m : h.getClass().getMethods())
                    if (m.getParameterCount() == 0 && m.getReturnType() == Screen.class) { getter = m; break; }
                if (getter == null) for (var f : h.getClass().getFields()) if (f.getType() == Screen.class) { field = f; break; }
            }
            return (Screen) (getter != null ? getter.invoke(h) : field != null ? field.get(h) : null);
        } catch (Throwable t) { return null; }
    }

    @Override protected void init() {
        int mask = ClientBridge.symMask, avail = ClientBridge.symEarned - ClientBridge.symSpent;
        int cx = width / 2, top = Math.max(8, height / 2 - 118);
        label(Component.translatable("parasitafilia.symbiont.panel").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD), cx, top);
        label(Component.translatable("parasitafilia.symbiont.points", avail, ClientBridge.symEarned).withStyle(ChatFormatting.GRAY), cx, top + 12);
        int colW = 124, gap = 10, y0 = top + 34;
        for (int b = 0; b < 3; b++) {
            int x = cx - (colW * 3 + gap * 2) / 2 + b * (colW + gap);
            label(Component.translatable("parasitafilia.symbiont.branch." + BRANCHES[b]).withStyle(COLORS[b], ChatFormatting.BOLD), x + colW / 2, y0);
            for (int t = 0; t < 3; t++) {
                int node = b * 3 + t, y = y0 + 14 + t * 34;
                if (t > 0) label(Component.literal("┃").withStyle(SimbionteArbol.has(mask, node - 1) ? COLORS[b] : ChatFormatting.DARK_GRAY), x + colW / 2, y - 12);
                addRenderableWidget(node(node, x, y, colW, mask, avail));
            }
        }
        // Innatas
        int yi = y0 + 14 + 3 * 34 + 4;
        label(Component.translatable("parasitafilia.symbiont.innate").withStyle(ChatFormatting.DARK_PURPLE), cx, yi);
        for (int i = 0; i < 6; i++) {
            boolean cost = i >= 4;
            label(Component.literal(cost ? "✘ " : "✔ ").append(Component.translatable("parasitafilia.symbiont.innate." + i))
                .withStyle(cost ? ChatFormatting.RED : ChatFormatting.GREEN), cx + (i % 2 == 0 ? -100 : 100), yi + 12 + (i / 2) * 11);
        }
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> onClose()).bounds(cx - 50, yi + 50, 100, 20).build());
    }

    private Button node(int node, int x, int y, int w, int mask, int avail) {
        boolean owned = SimbionteArbol.has(mask, node);
        boolean can = SimbionteArbol.canUnlock(mask, avail, node);
        boolean selected = owned && ClientBridge.symActive == node;
        String mark = owned ? (selected ? "★ " : "● ") : can ? "○ " : "· ";
        MutableComponent text = Component.literal(mark).append(Component.translatable("parasitafilia.symbiont.node." + SimbionteArbol.KEYS[node]));
        if (!owned) text.append(Component.literal(" (" + SimbionteArbol.COST[node] + ")"));
        text.withStyle(owned ? ChatFormatting.WHITE : can ? ChatFormatting.YELLOW : ChatFormatting.DARK_GRAY);
        MutableComponent tip = Component.translatable("parasitafilia.symbiont.node." + SimbionteArbol.KEYS[node]).withStyle(ChatFormatting.BOLD)
            .append(Component.literal("\n"))
            .append(Component.translatable("parasitafilia.symbiont.desc." + SimbionteArbol.KEYS[node]).withStyle(ChatFormatting.GRAY));
        if (SimbionteArbol.isActive(node)) tip.append(Component.literal("\n")).append(Component.translatable(owned ? "parasitafilia.symbiont.tip.select" : "parasitafilia.symbiont.tip.active").withStyle(ChatFormatting.AQUA));
        if (!owned && !can) tip.append(Component.literal("\n")).append(Component.translatable("parasitafilia.symbiont.tip.locked", SimbionteArbol.COST[node]).withStyle(ChatFormatting.RED));
        var btn = Button.builder(text, b -> {
            if (!owned && can) ClientPacketDistributor.sendToServer(new Red.SimbionteAccion(0, node));
            else if (owned && SimbionteArbol.isActive(node)) ClientPacketDistributor.sendToServer(new Red.SimbionteAccion(1, node));
        }).bounds(x, y, w, 20).tooltip(Tooltip.create(tip)).build();
        btn.active = can || (owned && SimbionteArbol.isActive(node)) || owned;
        return btn;
    }

    private void label(Component text, int centerX, int y) {
        int w = font.width(text);
        addRenderableWidget(new StringWidget(centerX - w / 2, y, w, 10, text, font));
    }

    @Override public boolean isPauseScreen() { return false; }
}

package br.com.runeorigins.client;

import br.com.runeorigins.RuneOrigins;
import br.com.runeorigins.rune.RuneRegistry;
import br.com.runeorigins.rune.RuneRegistry.Rune;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

final class RuneScreen extends Screen {
    private static final int COLUMNS = 3;
    private static final int PAGE_SIZE = 6;
    private static final int LINE_HEIGHT = 11;
    private final List<Rune> runes = RuneRegistry.all();
    private final List<Icon> icons = new ArrayList<>();
    private final Rune equipped;
    private final double attackSpeedPerStack;
    private Rune preview;
    private boolean waiting;
    private int left, top, panelWidth, bottom, detailsX, detailsBottom, scroll, page;

    private record Icon(Rune rune, Button button, ResourceLocation texture, ItemStack fallback) { }

    RuneScreen(Rune equipped, double attackSpeedPerStack) {
        super(Component.translatable("rune.runeorigins.menu"));
        this.equipped = equipped;
        this.attackSpeedPerStack = attackSpeedPerStack;
        preview = equipped == null ? runes.getFirst() : equipped;
        page = runes.indexOf(preview) / PAGE_SIZE;
    }

    @Override protected void init() {
        panelWidth = Math.min(488, width - 16);
        left = (width - panelWidth) / 2;
        top = Math.max(4, (height - 224) / 2);
        bottom = Math.min(height - 4, top + 224);
        int cell = Math.clamp(panelWidth / 12, 20, 32);
        detailsX = left + 18 + COLUMNS * (cell + 4);
        detailsBottom = bottom - 37;
        icons.clear();
        int pageStart = page * PAGE_SIZE;
        for (int index = 0; index < PAGE_SIZE && pageStart + index < runes.size(); index++) {
            Rune rune = runes.get(pageStart + index);
            int x = left + 12 + index % COLUMNS * (cell + 4);
            int y = top + 43 + index / COLUMNS * (cell + 4);
            Button button = addRenderableWidget(Button.builder(rune.title(), pressed -> {
                preview = rune;
                scroll = 0;
            }).bounds(x, y, cell, cell).tooltip(Tooltip.create(rune.title())).build());
            ResourceLocation texture = RuneOrigins.id("textures/gui/runes/" + rune.id() + ".png");
            boolean hasTexture = minecraft.getResourceManager().getResource(texture).isPresent();
            icons.add(new Icon(rune, button, hasTexture ? texture : null, new ItemStack(rune.icon())));
        }
        if (runes.size() > PAGE_SIZE) {
            int y = top + 47 + 2 * (cell + 4);
            var previous = addRenderableWidget(Button.builder(Component.literal("<"), button -> changePage(-1))
                .bounds(left + 12, y, 22, 18).build());
            var next = addRenderableWidget(Button.builder(Component.literal(">"), button -> changePage(1))
                .bounds(left + 38, y, 22, 18).build());
            previous.active = page > 0;
            next.active = pageStart + PAGE_SIZE < runes.size();
        }
        Component label = equipped == null ? Component.translatable("rune.runeorigins.equip") : Component.translatable("gui.done");
        int buttonWidth = Math.min(142, panelWidth - 24);
        var confirm = addRenderableWidget(Button.builder(label, button -> {
            if (equipped != null) onClose();
            else if (RuneClient.chooseRune(preview)) {
                waiting = true;
                button.active = false;
            }
        }).bounds(left + panelWidth - buttonWidth - 12, bottom - 29, buttonWidth, 20).build());
        confirm.active = !waiting;
    }

    private void changePage(int delta) {
        page += delta;
        preview = runes.get(page * PAGE_SIZE);
        scroll = 0;
        rebuildWidgets();
    }

    void acceptChoice() { if (waiting) onClose(); }

    @Override public boolean isPauseScreen() { return false; }
    @Override public void renderBackground(GuiGraphics graphics, int mx, int my, float partial) { }

    @Override public void render(GuiGraphics graphics, int mx, int my, float partial) {
        int right = left + panelWidth;
        graphics.fill(0, 0, width, height, 0xbd0b1019);
        graphics.fill(left, top, right, bottom, 0xff211b2b);
        graphics.fill(left, top, right, top + 2, 0xffc297ed);
        graphics.drawString(font, title, left + 12, top + 10, 0xfff0defd);
        Component header = equipped == null ? Component.translatable("rune.runeorigins.pick_one")
            : Component.translatable("rune.runeorigins.current", equipped.title());
        graphics.drawString(font, font.plainSubstrByWidth(header.getString(), panelWidth - 24), left + 12, top + 24, 0xffb8a7cc, false);
        graphics.drawString(font, preview.title(), detailsX, top + 44, 0xffe8bdff);
        var description = font.split(preview.description(), detailsWidth());
        var details = font.split(preview.details(attackSpeedPerStack), detailsWidth());
        int detailsTop = top + 59;
        if (detailsBottom > detailsTop) {
            graphics.enableScissor(detailsX, detailsTop, right - 11, detailsBottom);
            int y = detailsTop - scroll;
            for (var line : description) {
                graphics.drawString(font, line, detailsX, y, 0xffcceddd, false);
                y += LINE_HEIGHT;
            }
            y += LINE_HEIGHT;
            for (var line : details) {
                graphics.drawString(font, line, detailsX, y, 0xffe1d6e8, false);
                y += LINE_HEIGHT;
            }
            graphics.disableScissor();
        }
        super.render(graphics, mx, my, partial);
        for (Icon icon : icons) renderIcon(graphics, icon);
    }

    private void renderIcon(GuiGraphics graphics, Icon icon) {
        Button button = icon.button();
        int x = button.getX();
        int y = button.getY();
        int size = button.getWidth();
        int border = icon.rune() == preview ? 0xffdfb3ff : button.isHoveredOrFocused() ? 0xffae8ecb : 0xff634d75;
        graphics.fill(x, y, x + size, y + size, border);
        graphics.fill(x + 1, y + 1, x + size - 1, y + size - 1, 0xff31263e);
        int inset = (size - 16) / 2;
        if (icon.texture() == null) graphics.renderItem(icon.fallback(), x + inset, y + inset);
        else graphics.blit(icon.texture(), x + inset, y + inset, 0, 0, 16, 16, 16, 16);
        if (icon.rune() == equipped) graphics.fill(x + 2, y + size - 4, x + size - 2, y + size - 2, 0xff7adaab);
    }

    private int detailsWidth() { return Math.max(20, left + panelWidth - detailsX - 13); }

    @Override public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        if (x >= detailsX && y >= top + 58 && y <= detailsBottom && vertical != 0) {
            int lines = font.split(preview.description(), detailsWidth()).size()
                + font.split(preview.details(attackSpeedPerStack), detailsWidth()).size() + 1;
            int maxScroll = Math.max(0, lines * LINE_HEIGHT - (detailsBottom - top - 59));
            scroll = Math.clamp(scroll - (int) Math.round(vertical * 3 * LINE_HEIGHT), 0, maxScroll);
            return true;
        }
        return super.mouseScrolled(x, y, horizontal, vertical);
    }
}

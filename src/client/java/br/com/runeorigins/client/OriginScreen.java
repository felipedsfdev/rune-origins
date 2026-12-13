package br.com.runeorigins.client;

import br.com.runeorigins.Origin;
import br.com.runeorigins.RuneOrigins;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

final class OriginScreen extends Screen {
    private static final int COLUMNS = 3;
    private static final int LINE = 12;
    private static final int GUTTER = 4;
    private final Origin current;
    private final List<FormattedCharSequence> description = new ArrayList<>();
    private final List<AbilityLine> abilities = new ArrayList<>();
    private Origin selected;
    private int left, top, right, bottom, sidebar, tile, detailsTop, detailsBottom, cardHeight, detailHeight, scroll;

    private record AbilityLine(String key, List<FormattedCharSequence> lines) { }

    OriginScreen(Origin current) {
        super(Component.translatable("origins.runeorigins.title"));
        this.current = current;
        selected = current == Origin.NONE ? Origin.DARKIN : current;
    }

    @Override protected void init() {
        int panelWidth = Math.min(572, width - 14);
        int panelHeight = Math.min(320, height - 12);
        left = (width - panelWidth) / 2;
        top = (height - panelHeight) / 2;
        right = left + panelWidth;
        bottom = top + panelHeight;
        tile = Math.max(16, Math.min(39, Math.min(panelWidth / 12, (panelHeight - 82) / 4)));
        sidebar = left + 24 + COLUMNS * (tile + GUTTER);
        cardHeight = Math.max(34, Math.min(78, (panelHeight - 85) / 2));
        detailsTop = top + 38 + cardHeight + 11;
        detailsBottom = bottom - 42;

        for (Origin origin : Origin.values()) {
            if (origin == Origin.NONE) continue;
            int index = origin.ordinal() - 1;
            int x = left + 12 + index % COLUMNS * (tile + GUTTER);
            int y = top + 40 + index / COLUMNS * (tile + GUTTER);
            OriginTile button = addRenderableWidget(new OriginTile(origin, x, y));
            if (origin == selected) setInitialFocus(button);
        }
        int buttonWidth = Math.max(102, Math.min(164, right - sidebar - 16));
        Component confirm = Component.translatable(current == Origin.NONE ? "origins.runeorigins.confirm" : "gui.done");
        addRenderableWidget(new ConfirmButton(right - buttonWidth - 12, bottom - 30, buttonWidth, confirm, button -> {
            if (current == Origin.NONE) RuneClient.request(5, selected.id());
            onClose();
        }));
        rebuildDetails();
    }

    private void select(Origin origin) {
        selected = origin;
        scroll = 0;
        rebuildDetails();
    }

    private void rebuildDetails() {
        int available = Math.max(24, right - sidebar - 27);
        String originKey = "origins.runeorigins." + selected.id();
        description.clear();
        description.addAll(font.split(Component.translatable(originKey + ".description"), available));
        abilities.clear();
        detailHeight = description.size() * LINE + 30;
        for (int index = 0; index < selected.abilities.length; index++) {
            String key = RuneClient.ABILITIES[index].getTranslatedKeyMessage().getString();
            int keyWidth = Math.min(42, font.width(key) + 10);
            var lines = font.split(Component.translatableWithFallback(originKey + ".ability." + (index + 1), selected.abilities[index]),
                Math.max(18, available - keyWidth - 8));
            abilities.add(new AbilityLine(key, lines));
            detailHeight += Math.max(18, lines.size() * LINE + 7) + 3;
        }
        scroll(0);
    }

    @Override public boolean isPauseScreen() { return false; }
    @Override public void renderBackground(GuiGraphics graphics, int mx, int my, float partial) { }

    @Override public void render(GuiGraphics graphics, int mx, int my, float partial) {
        graphics.fillGradient(0, 0, width, height, 0xc5090b15, 0xe20c1019);
        graphics.fill(left - 2, top - 2, right + 2, bottom + 2, 0xff080b12);
        graphics.fill(left, top, right, bottom, 0xff171c29);
        graphics.fill(left, top, right, top + 2, 0xff667184);
        graphics.fill(left + 7, top + 9, left + 9, top + 30, OriginPalette.accent(selected));
        graphics.drawString(font, title, left + 15, top + 8, 0xfff7e8d8, false);
        Component subtitle = current == Origin.NONE ? Component.translatable("origins.runeorigins.prompt")
            : Component.translatable("origins.runeorigins.equipped", originName(current));
        graphics.drawString(font, font.plainSubstrByWidth(subtitle.getString(), right - left - 26), left + 15, top + 21, 0xffb4bccb, false);
        graphics.fill(left + 10, top + 34, right - 10, top + 35, 0xff343947);
        graphics.fill(left + 8, top + 39, sidebar - 6, detailsBottom, 0xff101621);
        renderCard(graphics);
        renderDetails(graphics);
        graphics.fill(left + 10, bottom - 36, right - 10, bottom - 35, 0xff343947);
        if (current != Origin.NONE && current == selected) {
            graphics.drawString(font, Component.translatable("origins.runeorigins.active"), left + 13, bottom - 23, 0xff9be1be, false);
        }
        super.render(graphics, mx, my, partial);
    }

    private void renderCard(GuiGraphics graphics) {
        int y = top + 40;
        int cardWidth = right - sidebar - 12;
        int artworkHeight = Math.clamp(128 * cardHeight / Math.max(1, cardWidth), 39, 64);
        graphics.blit(texture(selected, "card"), sidebar, y, cardWidth, cardHeight,
            0.0f, (64 - artworkHeight) / 2f, 128, artworkHeight, 128, 64);
        graphics.fill(sidebar, y + cardHeight - 20, sidebar + cardWidth, y + cardHeight, 0xd5101320);
        graphics.fill(sidebar, y + cardHeight - 1, sidebar + cardWidth, y + cardHeight, OriginPalette.accent(selected));
        String name = font.plainSubstrByWidth(originName(selected).getString(), cardWidth - 40);
        graphics.drawString(font, name, sidebar + 32, y + cardHeight - 14, 0xfffcf1e5, false);
        graphics.blit(texture(selected, "sigil"), sidebar + 5, y + cardHeight - 26, 22, 22, 0.0f, 0.0f, 24, 24, 24, 24);
    }

    private void renderDetails(GuiGraphics graphics) {
        if (detailsTop >= detailsBottom) return;
        int x = sidebar + 5;
        int contentRight = right - 21;
        graphics.enableScissor(sidebar, detailsTop, right - 16, detailsBottom);
        int y = detailsTop - scroll;
        for (var line : description) {
            graphics.drawString(font, line, x, y, 0xffdce0ea, false);
            y += LINE;
        }
        y += 9;
        graphics.drawString(font, Component.translatable("origins.runeorigins.abilities"), x, y, OriginPalette.accent(selected), false);
        y += 17;
        for (AbilityLine ability : abilities) {
            int keyWidth = Math.min(42, font.width(ability.key()) + 10);
            int rowHeight = Math.max(18, ability.lines().size() * LINE + 7);
            graphics.fill(x, y, contentRight, y + rowHeight, 0xff222a3a);
            graphics.fill(x, y, x + 2, y + rowHeight, OriginPalette.accent(selected));
            graphics.fill(x + 4, y + 3, x + keyWidth, y + 15, 0xff111825);
            graphics.drawString(font, font.plainSubstrByWidth(ability.key(), keyWidth - 8), x + 7, y + 5, 0xfff4e0bd, false);
            int textY = y + 5;
            for (var line : ability.lines()) {
                graphics.drawString(font, line, x + keyWidth + 6, textY, 0xffe4e9f3, false);
                textY += LINE;
            }
            y += rowHeight + 3;
        }
        graphics.disableScissor();
        int visible = detailsBottom - detailsTop;
        if (detailHeight > visible) {
            int thumb = Math.min(visible, Math.max(9, visible * visible / detailHeight));
            int thumbY = detailsTop + (visible - thumb) * scroll / (detailHeight - visible);
            graphics.fill(right - 15, detailsTop, right - 12, detailsBottom, 0xff313848);
            graphics.fill(right - 15, thumbY, right - 12, thumbY + thumb, OriginPalette.accent(selected));
        }
    }

    private void scroll(int delta) {
        int limit = Math.max(0, detailHeight - Math.max(0, detailsBottom - detailsTop));
        scroll = Math.clamp(scroll + delta, 0, limit);
    }

    @Override public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        if (x >= sidebar && x <= right && y >= top + 40 && y <= detailsBottom) {
            scroll((int) Math.round(-vertical * (LINE * 3)));
            return true;
        }
        return super.mouseScrolled(x, y, horizontal, vertical);
    }

    @Override public boolean keyPressed(int key, int scan, int modifiers) {
        if (key == GLFW.GLFW_KEY_PAGE_UP || key == GLFW.GLFW_KEY_PAGE_DOWN) {
            scroll((key == GLFW.GLFW_KEY_PAGE_UP ? -1 : 1) * Math.max(LINE, detailsBottom - detailsTop - LINE));
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    private static Component originName(Origin origin) {
        return Component.translatableWithFallback("origins.runeorigins." + origin.id() + ".name", origin.title);
    }

    private static ResourceLocation texture(Origin origin, String suffix) {
        return RuneOrigins.id("textures/gui/origins/" + origin.id() + "_" + suffix + ".png");
    }

    private final class OriginTile extends Button {
        private final Origin origin;
        private final ResourceLocation sigil;

        private OriginTile(Origin origin, int x, int y) {
            super(x, y, tile, tile, originName(origin), button -> select(origin), DEFAULT_NARRATION);
            this.origin = origin;
            sigil = texture(origin, "sigil");
            setTooltip(Tooltip.create(originName(origin)));
        }

        @Override protected void renderWidget(GuiGraphics graphics, int mx, int my, float partial) {
            int x = getX();
            int y = getY();
            int size = getWidth();
            int border = selected == origin ? OriginPalette.accent(origin) : isHoveredOrFocused() ? 0xff9ba7b8 : 0xff333d4e;
            graphics.fill(x, y, x + size, y + size, border);
            graphics.fill(x + 1, y + 1, x + size - 1, y + size - 1, selected == origin ? 0xff2d3444 : 0xff1e2634);
            int iconSize = Math.min(25, size - 5);
            int inset = (size - iconSize) / 2;
            graphics.blit(sigil, x + inset, y + inset, iconSize, iconSize, 0.0f, 0.0f, 24, 24, 24, 24);
            if (current == origin) graphics.fill(x + 3, y + size - 4, x + size - 3, y + size - 2, 0xff9be1be);
        }
    }

    private final class ConfirmButton extends Button {
        private ConfirmButton(int x, int y, int width, Component message, OnPress action) {
            super(x, y, width, 20, message, action, DEFAULT_NARRATION);
        }

        @Override protected void renderWidget(GuiGraphics graphics, int mx, int my, float partial) {
            int x = getX();
            int y = getY();
            int right = x + getWidth();
            int accent = OriginPalette.accent(selected);
            graphics.fill(x, y, right, y + 20, isHoveredOrFocused() ? accent : 0xff697588);
            graphics.fill(x + 1, y + 1, right - 1, y + 19, isHoveredOrFocused() ? 0xff3a4357 : 0xff262f40);
            graphics.fill(x + 1, y + 1, x + 3, y + 19, accent);
            graphics.drawCenteredString(font, getMessage(), x + getWidth() / 2 + 1, y + 6, 0xfffbf1e4);
        }
    }
}

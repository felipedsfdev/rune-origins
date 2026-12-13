package br.com.runeorigins.client;

import br.com.runeorigins.Origin;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

final class OriginScreen extends Screen {
    private final Origin current;
    private Origin selected;
    private int left, top, panelWidth;

    OriginScreen(Origin current) {
        super(Component.literal("Origens Rúnicas"));
        this.current = current;
        this.selected = current == Origin.NONE ? Origin.DARKIN : current;
    }

    @Override protected void init() {
        panelWidth = Math.min(width - 18, 498);
        left = (width - panelWidth) / 2;
        top = Math.max(5, (height - 237) / 2);
        int buttonWidth = Math.min(93, (panelWidth - 35) / 5);
        for (Origin origin : Origin.values()) {
            if (origin == Origin.NONE) continue;
            int index = origin.ordinal() - 1;
            int x = left + 12 + index % 2 * (buttonWidth + 4);
            int y = top + 39 + index / 2 * 23;
            addRenderableWidget(Button.builder(Component.literal(origin.title), button -> selected = origin).bounds(x, y, buttonWidth, 20).build());
        }
        int confirmX = left + panelWidth - 151;
        addRenderableWidget(Button.builder(Component.literal(current == Origin.NONE ? "Escolher origem" : "Voltar"), button -> {
            if (current == Origin.NONE) RuneClient.request(5, selected.id());
            onClose();
        }).bounds(confirmX, Math.min(height - 25, top + 208), 139, 20).build());
    }

    @Override public boolean isPauseScreen() { return false; }

    @Override public void render(GuiGraphics graphics, int mx, int my, float partial) {
        graphics.fill(0, 0, width, height, 0xbd0b1019);
        graphics.fill(left, top, left + panelWidth, Math.min(height - 3, top + 235), 0xff211b2b);
        graphics.fill(left, top, left + panelWidth, top + 2, 0xffc297ed);
        graphics.drawString(font, title, left + 12, top + 10, 0xfff0defd);
        graphics.drawString(font, current == Origin.NONE ? "Escolha sua origem para começar" : "Sua origem · " + current.title,
            left + 12, top + 23, 0xffb8a7cc, false);
        int detailsX = left + 22 + 2 * (Math.min(93, (panelWidth - 35) / 5) + 4);
        int textWidth = left + panelWidth - detailsX - 11;
        graphics.drawString(font, selected.title, detailsX, top + 40, 0xffe8bdff);
        int y = top + 56;
        for (var line : font.split(Component.literal(description(selected)), textWidth)) {
            if (y > top + 119) break;
            graphics.drawString(font, line, detailsX, y, 0xffe1d6e8, false);
            y += 10;
        }
        for (int i = 0; i < selected.abilities.length; i++) {
            var key = RuneClient.ABILITIES[i].getTranslatedKeyMessage().getString();
            graphics.drawString(font, font.plainSubstrByWidth(key + " · " + selected.abilities[i], textWidth), detailsX, top + 130 + i * 13, 0xffcceddd, false);
        }
        graphics.drawString(font, "Controles em Opções", left + 12, Math.min(height - 22, top + 213), 0xffb8a7cc, false);
        super.render(graphics, mx, my, partial);
    }

    @Override public void renderBackground(GuiGraphics graphics, int mx, int my, float partial) { }

    private static String description(Origin origin) {
        return switch (origin) {
            case DARKIN -> "Encontre o altar para despertar. A forma Darkin fortalece armas e ferramentas, corre mais e se cura com abates. Sofre decomposição e perde a visão após 25 s.";
            case PIRATE -> "Pesca valiosa, pilhagem, saque em combate e dano contra afogados. Afoga-se de imediato, corre menos e perde o inventário na morte. Use um saco de cinco espaços.";
            case UNDEAD -> "Acumule almas para receber força, mobilidade, dano, voo e renascimento. Flechas passam por você. Evite o sol e coma apenas carne podre ou olho de aranha.";
            case VOID -> "Golpes acumulam uma marca explosiva. Cristais, abates, uma visita ao End e Jax liberam três evoluções. Há mais fome, fraqueza sob luz e repouso abaixo de Y −20.";
            case NINJA -> "Escale paredes, ataque com enxadas, lute no escuro e arremesse shurikens. Pés silenciosos e quedas seguras. Claridade, machados e armaduras pesadas atrapalham.";
            case HEX -> "Gaste redstone como combustível vital. Use equipamento metálico para saltar e encontre o manual para fabricar dispositivos, portais, torretas e armaduras.";
            case ZAUN -> "Poções e efeitos de nível II. Reponha a barra bebendo poções. A injeção repetida reduz sua capacidade química. Acesso a Piltover permite negociar com aldeões.";
            case ROBOT -> "Chassi alto, 40 pontos de vida e mãos de ferro. Coma minérios e evite água. Recupere membros caídos e use óleo. Dois blocos de ferro permitem dormir.";
            case NOXUS -> "Machados acertam críticos. Abates curam, absorvem e fortalecem aliados. Longa inatividade traz penalidades. Arcos, poções bebíveis e domesticação são proibidos.";
            case ICE -> "Deslize no gelo, congele a água e aplique lentidão a inimigos. Biomas quentes e fogo são perigosos. Recarregue a esfera glacial com gelo.";
            case YORDLE -> "Um bloco de altura, pés leves e flutuação. Pode viajar num Robô. Use elmo ou armadura retrátil. Fabrique terra fértil e repare equipamento.";
            case VASTAYA -> "Cace bruxas, conserve a fome com abates e aproveite carne crua como cozida. É herói nas vilas, mas sofre em estruturas e recebe mais dano de fogo.";
            default -> "";
        };
    }
}

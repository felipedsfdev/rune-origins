package br.com.runeorigins;

import java.util.Locale;

public enum Origin {
    NONE("Sem origem"), DARKIN("Darkin", "Ruptura", "Travessia espectral", "Metamorfose"),
    PIRATE("Pirata", "Gole de coragem", "Canhão"), UNDEAD("Morto-vivo", "Sifão de almas"),
    VOID("Vazio", "Enxame do Vazio"), NINJA("Ninja", "Salto furtivo"), HEX("Hexcientista", "Salto hextec"),
    ZAUN("Zaunita", "Mistura instável", "Nuvem química", "Injeção", "Neutralização"),
    ROBOT("Robô", "Sobrecarga", "Impacto retardado"), NOXUS("Noxiano", "Postura ofensiva", "Marcha de guerra", "Provocar invasão"),
    ICE("Glacinata", "Passos congelados"), YORDLE("Yordle", "Olhar adorável", "Primavera", "Torre de cura", "Mochila"),
    VASTAYA("Vastaya", "Emboscada", "Dança imobilizadora", "Instinto caçador");

    public final String title;
    public final String[] abilities;

    Origin(String title, String... abilities) {
        this.title = title;
        this.abilities = abilities;
    }

    public String id() { return name().toLowerCase(Locale.ROOT); }

    public static Origin byId(String id) {
        for (Origin origin : values()) if (origin.id().equals(id)) return origin;
        return NONE;
    }
}

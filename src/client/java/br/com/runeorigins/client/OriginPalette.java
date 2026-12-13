package br.com.runeorigins.client;

import br.com.runeorigins.Origin;

final class OriginPalette {
    static int accent(Origin origin) {
        return switch (origin) {
            case DARKIN -> 0xffef7169;
            case PIRATE -> 0xfff2bc6d;
            case UNDEAD -> 0xff8ad7c7;
            case VOID -> 0xffc59afa;
            case NINJA -> 0xffb0b5e0;
            case HEX -> 0xff75dbec;
            case ZAUN -> 0xffb7de80;
            case ROBOT -> 0xfff1aa6b;
            case NOXUS -> 0xfff29c88;
            case ICE -> 0xffa5e4ff;
            case YORDLE -> 0xffffd28a;
            case VASTAYA -> 0xffe9a4bd;
            case NONE -> 0xffcbd2df;
        };
    }

    private OriginPalette() { }
}

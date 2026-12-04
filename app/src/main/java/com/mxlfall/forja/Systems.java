package com.mxlfall.forja;
import java.util.Locale;
final class Systems {
    static final String[][] GROUPS = {
        {"Nintendo","Nintendo (NES)","Super Nintendo (SNES)","Nintendo 64 (N64)","Game Boy","Game Boy Color","Game Boy Advance","Nintendo DS"},
        {"Sony","PlayStation (PSX)","PlayStation Portable (PSP)"},
        {"PC","Visual Novel","RPG Maker"},
        {"Celular","Java ME"},
        {"Atari","Atari 2600","Atari 5200","Atari 7800"},
        {"SEGA","Master System","Mega Drive","Game Gear","Dreamcast"}
    };
    static String classify(String name) {
        String n=name.toLowerCase(Locale.ROOT);
        int p=n.lastIndexOf('.');
        if(p<0) return null;
        switch(n.substring(p+1)) {
            case "nes": return GROUPS[0][1];
            case "sfc": case "smc": return GROUPS[0][2];
            case "n64": case "z64": case "v64": return GROUPS[0][3];
            case "gb": return GROUPS[0][4];
            case "gbc": return GROUPS[0][5];
            case "gba": return GROUPS[0][6];
            case "nds": return GROUPS[0][7];
            case "cue": return GROUPS[1][1];
            case "cso": return GROUPS[1][2];
            case "jar": return GROUPS[3][1];
            case "a26": return GROUPS[4][1];
            case "a52": return GROUPS[4][2];
            case "a78": return GROUPS[4][3];
            case "sms": return GROUPS[5][1];
            case "md": case "gen": return GROUPS[5][2];
            case "gg": return GROUPS[5][3];
            case "gdi": case "cdi": return GROUPS[5][4];
            default: return null;
        }
    }
}

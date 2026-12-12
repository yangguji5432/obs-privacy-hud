package local.obsprivacy;

import static local.obsprivacy.ConsoleLayout.Key;

/** Maps the UI's affirmative labels to the existing persisted settings, including inverted flags. */
final class SettingsChoice {
    private SettingsChoice() {}
    static boolean individual(Key key) {
        return switch(key) {
            case INVENTORY,CONTAINERS,SCOREBOARD,CHAT,TAB_LIST,DEBUG,MODS,MENUS -> true;
            default -> false;
        };
    }
    static boolean selected(Privacy.Settings s, Key key) {
        return switch(key) {
            case MASTER -> s.allHud;
            case INVENTORY -> s.showInventory;
            case CONTAINERS -> s.showContainers;
            case SCOREBOARD -> !s.scoreboard;
            case CHAT -> !s.chat;
            case TAB_LIST -> !s.tab;
            case DEBUG -> !s.debugText;
            case MODS -> s.showModHud;
            case MENUS -> s.showMenus;
            case FPS30 -> s.captureFps()==30;
            case FPS60 -> s.captureFps()==60;
            case P540,P720,P1080,NATIVE -> s.captureResolution()==CaptureBudget.Resolution.valueOf(key.name());
            default -> false;
        };
    }
    static boolean active(Privacy.Settings s, Key key) {
        return !individual(key) || !s.allHud;
    }
    static void apply(Privacy.Settings s,Key key) {
        if(!active(s,key)) return;
        switch(key) {
            case MASTER -> s.allHud=!s.allHud;
            case INVENTORY -> s.showInventory=!s.showInventory;
            case CONTAINERS -> s.showContainers=!s.showContainers;
            case SCOREBOARD -> s.scoreboard=!s.scoreboard;
            case CHAT -> s.chat=!s.chat;
            case TAB_LIST -> s.tab=!s.tab;
            case DEBUG -> s.debugText=!s.debugText;
            case MODS -> s.showModHud=!s.showModHud;
            case MENUS -> s.showMenus=!s.showMenus;
            case FPS30 -> s.captureRate=30;
            case FPS60 -> s.captureRate=60;
            case P540,P720,P1080,NATIVE -> s.resolution=CaptureBudget.Resolution.valueOf(key.name());
            default -> { }
        }
    }
    static int fingerprint(Privacy.Settings s) {
        int key=s.captureFps()==60?1:0;
        key=key*4+s.captureResolution().ordinal();
        for(Key part : new Key[]{Key.MASTER,Key.INVENTORY,Key.CONTAINERS,Key.SCOREBOARD,Key.CHAT,Key.TAB_LIST,Key.DEBUG,Key.MODS,Key.MENUS})
            key=key*2+(selected(s,part)?1:0);
        return key;
    }
}

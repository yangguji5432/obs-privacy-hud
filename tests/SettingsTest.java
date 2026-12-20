package local.obsprivacy;

import com.google.gson.JsonParseException;

public final class SettingsTest {
    private static void reject(String raw) {
        try { Privacy.parseSettings(raw); }
        catch (JsonParseException expected) { return; }
        throw new AssertionError("Accepted malformed privacy config: " + raw);
    }

    public static void main(String[] args) {
        for (String key : new String[]{"chat", "scoreboard", "tab", "debugText", "allHud",
                "showInventory", "showContainers", "showModHud"}) {
            for (String bad : new String[]{"\"treu\"", "1", "null"})
                reject("{\"" + key + "\":" + bad + "}");
        }
        reject("");
        reject("null");
        reject("{chat:false}");
        var old = Privacy.parseSettings("{\"fps\":20,\"port\":1234,\"chat\":false}");
        if (old.chat || !old.tab || !old.showModHud || old.captureFps() != 30)
            throw new AssertionError("Legacy defaults or explicit opt-in changed");
        var copy = Privacy.parseSettings(Privacy.JSON.toJson(old));
        if (!Privacy.JSON.toJson(copy).equals(Privacy.JSON.toJson(old)))
            throw new AssertionError("Configuration did not round trip");
        System.out.println("PASS: 27 invalid settings rejected, legacy migration and round trip.");
    }
}

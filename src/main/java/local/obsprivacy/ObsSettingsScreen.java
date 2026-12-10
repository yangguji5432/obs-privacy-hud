package local.obsprivacy;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.util.function.BooleanSupplier;

public final class ObsSettingsScreen extends Screen {
    private final Screen parent;
    private final Privacy.Settings options = Privacy.editableSettings();
    private String status = "";
    private final Button[] individual = new Button[7];
    private final Button[] fpsButtons = new Button[2];
    private final Button[] resolutionButtons = new Button[CaptureBudget.Resolution.values().length];

    public ObsSettingsScreen(Screen parent) {
        super(Component.literal("OBS 直播显示设置"));
        this.parent = parent;
    }
    @Override protected void init() {
        int top = contentTop(), left = width / 2 - 110, right = left + 112;
        for (int i = 0; i < fpsButtons.length; i++) {
            final int value = i == 0 ? 30 : 60;
            fpsButtons[i] = addRenderableWidget(Button.builder(fpsLabel(value), b -> {
                options.captureRate = value;
                refreshCaptureChoices();
            }).bounds(left + 112*i, top + 14, 108, 18).build());
        }
        for (CaptureBudget.Resolution resolution : CaptureBudget.Resolution.values()) {
            int index = resolution.ordinal();
            resolutionButtons[index] = addRenderableWidget(Button.builder(resolutionLabel(resolution), b -> {
                options.resolution = resolution;
                refreshCaptureChoices();
            }).bounds(left + 56*index, top + 36, 52, 18).build());
        }
        addRenderableWidget(Button.builder(label("全隐藏", () -> options.allHud), b -> {
            options.allHud = !options.allHud;
            updateActive();
            b.setMessage(label("全隐藏", () -> options.allHud));
        }).bounds(left, top + 62, 108, 18).build());
        individual[0] = toggle("显示背包", right, top + 62, () -> options.showInventory, () -> options.showInventory = !options.showInventory);
        individual[1] = toggle("显示箱子／容器", left, top + 82, () -> options.showContainers, () -> options.showContainers = !options.showContainers);
        individual[2] = toggle("显示计分板", right, top + 82, () -> !options.scoreboard, () -> options.scoreboard = !options.scoreboard);
        individual[3] = toggle("显示聊天", left, top + 102, () -> !options.chat, () -> options.chat = !options.chat);
        individual[4] = toggle("显示 Tab 列表", right, top + 102, () -> !options.tab, () -> options.tab = !options.tab);
        individual[5] = toggle("显示 F3 调试文字", left, top + 122, () -> !options.debugText, () -> options.debugText = !options.debugText);
        individual[6] = toggle("显示模组 HUD", right, top + 122, () -> options.showModHud, () -> options.showModHud = !options.showModHud);
        updateActive();
        addRenderableWidget(Button.builder(Component.literal("保存"), b -> {
            if (Privacy.saveSettings(options)) onClose();
            else status = "保存失败，请检查 config 文件权限";
        }).bounds(left, top + 160, 108, 20).build());
        addRenderableWidget(Button.builder(Component.literal("取消"), b -> onClose())
            .bounds(right, top + 160, 108, 20).build());
    }
    private int contentTop() { return Math.max(4, (height - 214) / 2); }
    private Component fpsLabel(int value) {
        return Component.literal((options.captureFps() == value ? "✓ " : "") + value + " FPS");
    }
    private Component resolutionLabel(CaptureBudget.Resolution value) {
        return Component.literal((options.captureResolution() == value ? "✓ " : "") + value.label);
    }
    private void refreshCaptureChoices() {
        fpsButtons[0].setMessage(fpsLabel(30));
        fpsButtons[1].setMessage(fpsLabel(60));
        for (var value : CaptureBudget.Resolution.values())
            resolutionButtons[value.ordinal()].setMessage(resolutionLabel(value));
    }
    private void updateActive() {
        for (Button b : individual) if (b != null) b.active = !options.allHud;
    }
    private Button toggle(String name, int x, int y, BooleanSupplier current, Runnable toggle) {
        return addRenderableWidget(Button.builder(label(name, current), b -> {
            toggle.run();
            b.setMessage(label(name, current));
        }).bounds(x, y, 108, 18).build());
    }
    private static Component label(String name, BooleanSupplier current) {
        return Component.literal(name + "：" + (current.getAsBoolean() ? "开" : "关"));
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g, int x, int y, float partial) {
        super.extractRenderState(g, x, y, partial);
        int top = contentTop();
        g.centeredText(font, getTitle(), width / 2, top, 0xffffffff);
        g.centeredText(font, "开启箱子后，SkyBlock 箱式菜单和物品也可能显示", width / 2, top + 145, 0xffffd479);
        String line = status.isEmpty() ? SpoutOutput.status() : status;
        g.centeredText(font, line, width / 2, top + 187, 0xffdddddd);
        g.centeredText(font, SpoutOutput.name(), width / 2, top + 200, 0xffbbbbbb);
    }
    @Override public void onClose() { Minecraft.getInstance().gui.setScreen(parent); }
}

package local.obsprivacy;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class ObsSettingsScreen extends Screen {
    private static final int TEXT = 0xfff2f6ff, MUTED = 0xffacbcd1, DIM = 0xff8492a7;
    private static final int MINT = 0xff6de6c4, INK = 0xff09251f, AMBER = 0xffffcb80;
    private static final int PANEL = 0xff131b29, LINE = 0xff324055, TILE = 0xff212d40;

    private final Screen parent;
    private final Privacy.Settings options = Privacy.editableSettings();
    private final List<Control> controls = new ArrayList<>();
    private boolean saveFailed;
    private int left, right, top, bottom, rateX, choiceY, gridY, row, actionY;

    public ObsSettingsScreen(Screen parent) {
        super(Component.literal("OBS 直播设置"));
        this.parent = parent;
    }

    @Override protected void init() {
        controls.clear();
        // Minecraft scales coordinates with GUI scale. Keep the footer within a 320 x 240 GUI.
        int span = Math.min(368, width - 36);
        left = (width - span) / 2;
        right = left + span;
        int space = Math.clamp((height - 220) / 10, 0, 7);
        row = 20 + space;
        int panelHeight = 212 + 10 * space;
        top = (height - panelHeight) / 2;
        bottom = top + panelHeight;
        choiceY = top + 43 + 2 * space;
        gridY = choiceY + row + 16 + 2 * space;
        actionY = bottom - row - 4;
        int groupWidth = (span - 12) * 2 / 3;
        rateX = left + groupWidth + 12;
        var sizes = CaptureBudget.Resolution.values();
        for (var value : sizes) {
            int i = value.ordinal();
            int x = left + i * (groupWidth + 2) / sizes.length;
            int end = left + (i + 1) * (groupWidth + 2) / sizes.length - 2;
            add(value.label, Kind.CHOICE, x, choiceY, end - x,
                () -> options.captureResolution() == value, () -> options.resolution = value);
        }
        int half = (right - rateX - 2) / 2;
        for (int fps : new int[]{30, 60}) {
            int x = fps == 30 ? rateX : rateX + half + 2;
            add(fps + " FPS", Kind.CHOICE, x, choiceY, fps == 30 ? half : right - x,
                () -> options.captureFps() == fps, () -> options.captureRate = fps);
        }
        toggle(0, "仅显示世界", () -> options.allHud, () -> options.allHud = !options.allHud);
        toggle(1, "模组 HUD", () -> options.showModHud, () -> options.showModHud = !options.showModHud);
        toggle(2, "聊天消息", () -> !options.chat, () -> options.chat = !options.chat);
        toggle(3, "玩家背包", () -> options.showInventory, () -> options.showInventory = !options.showInventory);
        toggle(4, "计分板", () -> !options.scoreboard, () -> options.scoreboard = !options.scoreboard);
        toggle(5, "箱子与容器", () -> options.showContainers, () -> options.showContainers = !options.showContainers);
        toggle(6, "玩家列表  Tab", () -> !options.tab, () -> options.tab = !options.tab);
        toggle(7, "调试信息  F3", () -> !options.debugText, () -> options.debugText = !options.debugText);
        add("取消", Kind.CANCEL, right - 120, actionY, 48, () -> false, this::onClose);
        add("保存设置", Kind.SAVE, right - 66, actionY, 66, () -> false, () -> {
            if (Privacy.saveSettings(options)) onClose();
            else saveFailed = true;
        });
        refresh();
    }

    private void toggle(int slot, String name, BooleanSupplier checked, Runnable press) {
        int mid = (left + right) / 2;
        int x = slot % 2 == 0 ? left : mid + 3;
        int end = slot % 2 == 0 ? mid - 3 : right;
        add(name, slot == 0 ? Kind.MASTER : Kind.TOGGLE, x, gridY + slot / 2 * row, end - x, checked, press);
    }

    private void add(String name, Kind kind, int x, int y, int w, BooleanSupplier checked, Runnable press) {
        controls.add(addRenderableWidget(new Control(name, kind, x, y, w, row - 3, checked, press)));
    }

    private void refresh() {
        for (Control control : controls) {
            control.active = control.kind != Kind.TOGGLE || !options.allHud;
            String suffix = switch (control.kind) {
                case CHOICE -> control.checked.getAsBoolean() ? "，已选中" : "";
                case TOGGLE, MASTER -> !control.active ? "，已停用" : control.checked.getAsBoolean() ? "，开" : "，关";
                default -> "";
            };
            control.setMessage(Component.literal(control.label + suffix));
        }
    }

    private enum Kind { CHOICE, MASTER, TOGGLE, CANCEL, SAVE }

    // Keep vanilla click, keyboard navigation, sounds and narration. Only the visuals are custom.
    private final class Control extends Button {
        private final String label;
        private final Kind kind;
        private final BooleanSupplier checked;

        Control(String label, Kind kind, int x, int y, int w, int h, BooleanSupplier checked, Runnable press) {
            super(x, y, w, h, Component.literal(label), button -> {
                press.run();
                ObsSettingsScreen.this.refresh();
            }, DEFAULT_NARRATION);
            this.label = label;
            this.kind = kind;
            this.checked = checked;
        }

        @Override protected void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float partial) {
            int x = getX(), y = getY(), end = x + getWidth(), base = y + getHeight();
            int center = (y + base) / 2;
            boolean hot = active && isHoveredOrFocused();
            boolean on = active && checked.getAsBoolean();
            boolean toggle = kind == Kind.TOGGLE || kind == Kind.MASTER;
            int bg = !active ? 0xff1a2332 : hot ? 0xff33455c : TILE;
            if (kind == Kind.SAVE) bg = hot ? 0xffa0f8db : MINT;
            else if (on && !toggle) bg = hot ? 0xff23594f : 0xff19463f;
            else if (kind == Kind.MASTER) bg = hot ? 0xff28505a : 0xff203944;
            g.fill(x, y, end, base, bg);
            if (hot) g.outline(x, y, getWidth(), getHeight(), isFocused() ? TEXT : MINT);
            if (toggle) {
                if (kind == Kind.MASTER) g.fill(x, y + 3, x + 2, base - 3, MINT);
                draw(g, label, x + 8, center - 4, active ? TEXT : DIM);
                int track = end - 27;
                g.fill(track, center - 5, track + 19, center + 5, !active ? LINE : on ? MINT : 0xff52617a);
                int thumb = track + (on ? 11 : 2);
                g.fill(thumb, center - 3, thumb + 6, center + 3, !active ? DIM : on ? INK : TEXT);
            } else {
                if (on) g.fill(x, base - 2, end, base, MINT);
                draw(g, label, (x + end - font.width(label)) / 2, center - 4,
                    kind == Kind.SAVE ? INK : on ? MINT : TEXT);
            }
        }
    }

    private void draw(GuiGraphicsExtractor g, String text, int x, int y, int color) {
        g.text(font, text, x, y, color, false);
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int x, int y, float partial) {
        g.fill(left - 13, top + 3, right + 13, bottom + 4, 0x60000000);
        g.fill(left - 12, top, right + 12, bottom, PANEL);
        g.outline(left - 12, top, right - left + 24, bottom - top, LINE);
        int cy = (top + choiceY - 16) / 2;
        // Pixel monitor with a signal indicator.
        g.outline(left, cy - 6, 15, 10, MINT);
        g.fill(left + 6, cy + 4, left + 9, cy + 6, MINT);
        g.fill(left + 3, cy + 6, left + 12, cy + 7, MINT);
        g.fill(left + 3, cy - 3, left + 6, cy, MINT);
        draw(g, getTitle().getString(), left + 22, cy - 4, TEXT);
        var state = SpoutOutput.state();
        int color = switch (state) {
            case LIVE -> MINT;
            case STARTING, IDLE -> MUTED;
            default -> AMBER;
        };
        int statusX = right - font.width(state.label);
        g.fill(statusX - 9, cy - 2, statusX - 5, cy + 2, color);
        draw(g, state.label, statusX, cy - 4, color);
        g.fill(left, choiceY - 17, right, choiceY - 16, LINE);
        draw(g, "输出分辨率", left, choiceY - 12, MUTED);
        draw(g, "帧率", rateX, choiceY - 12, MUTED);
        draw(g, "观众可见内容", left, gridY - 13, MINT);
        String scope = "仅影响 OBS 画面";
        draw(g, scope, right - font.width(scope), gridY - 13, MUTED);
        boolean warn = !options.allHud && options.showContainers;
        String hint = saveFailed ? "保存失败，请检查 config 文件夹权限"
            : state == SpoutOutput.State.CONFIG_ERROR ? "配置读取失败，保存将覆盖原文件，请先检查配置"
            : options.allHud ? "仅输出世界画面，其他开关的选择已保留"
            : warn ? "箱子已开启，SkyBlock 菜单和物品也可能出现在直播中"
            : "开启箱子后，观众也可能看到 SkyBlock 菜单和物品";
        int hintY = (gridY + 4 * row - 3 + actionY) / 2 - 4;
        draw(g, hint, left, hintY, saveFailed ? 0xffff9999
            : warn || state == SpoutOutput.State.CONFIG_ERROR ? AMBER : MUTED);
        draw(g, SpoutOutput.name(), left, actionY + (row - 3) / 2 - 4, MUTED);
        super.extractRenderState(g, x, y, partial);
    }

    @Override public void onClose() { Minecraft.getInstance().gui.setScreen(parent); }
}

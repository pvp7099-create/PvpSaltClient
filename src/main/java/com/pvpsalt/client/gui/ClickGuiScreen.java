package com.pvpsalt.client.gui;

import com.mojang.blaze3d.platform.InputConstants;
import com.pvpsalt.client.PvpSaltClient;
import com.pvpsalt.client.config.ConfigManager;
import com.pvpsalt.client.module.Category;
import com.pvpsalt.client.module.Module;
import com.pvpsalt.client.module.ModuleManager;
import com.pvpsalt.client.setting.Setting;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Prestige-style click screen: category sidebar, search bar, module rows with toggles, expandable settings. */
public class ClickGuiScreen extends Screen {
    private static final int ACCENT = 0xFF8B5CF6, BG = 0xF0141418, SIDE = 0xFF0F0F13, ROW = 0xFF1C1C22,
        ROW_HOVER = 0xFF25252D, TEXT = 0xFFE6E6EA, DIM = 0xFF8A8A94, OFF = 0xFF3A3A44;
    private static final int W = 500, H = 320, SIDEW = 108, ROWH = 22, SETH = 18, GAP = 2;

    private record Row(Module m, Setting s, int kind, int y, int h) {} // kind: 0 module, 1 setting, 2 keybind

    private Category selected = Category.COMBAT;
    private final Set<Module> expanded = new HashSet<>();
    private String search = "";
    private boolean searchFocus;
    private double scroll;
    private Module listening;
    private Setting.Num dragging;
    private int px, py;

    public ClickGuiScreen() { super(Component.literal("PvpSaltClient")); }

    @Override public boolean isPauseScreen() { return false; }

    @Override
    public void removed() { ConfigManager.save(); }

    // ---- layout -----------------------------------------------------------
    private int cx() { return px + SIDEW + 10; }
    private int cy() { return py + 40; }
    private int cw() { return W - SIDEW - 20; }
    private int ch() { return H - 50; }

    private List<Row> rows() {
        ModuleManager mm = PvpSaltClient.modules;
        List<Module> list = new ArrayList<>();
        if (search.isEmpty()) list.addAll(mm.byCategory(selected));
        else for (Module m : mm.modules) if (m.name.toLowerCase().contains(search.toLowerCase())) list.add(m);
        List<Row> rows = new ArrayList<>();
        int y = 0;
        for (Module m : list) {
            rows.add(new Row(m, null, 0, y, ROWH)); y += ROWH + GAP;
            if (expanded.contains(m)) {
                for (Setting s : m.settings) { rows.add(new Row(m, s, 1, y, SETH)); y += SETH + GAP; }
                rows.add(new Row(m, null, 2, y, SETH)); y += SETH + GAP + 4;
            }
        }
        return rows;
    }

    private int totalHeight(List<Row> rows) {
        if (rows.isEmpty()) return 0;
        Row l = rows.get(rows.size() - 1);
        return l.y() + l.h();
    }

    private void clampScroll(List<Row> rows) {
        scroll = Math.max(0, Math.min(scroll, Math.max(0, totalHeight(rows) - ch())));
    }

    // ---- render -----------------------------------------------------------
    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        px = (width - W) / 2;
        py = (height - H) / 2;
        g.fill(0, 0, width, height, 0x80000000);
        g.fill(px, py, px + W, py + H, BG);
        g.fill(px, py, px + SIDEW, py + H, SIDE);
        g.fill(px, py, px + 2, py + H, ACCENT);

        g.drawString(font, "PvpSalt", px + 12, py + 12, ACCENT, false);
        g.drawString(font, "Client", px + 12 + font.width("PvpSalt "), py + 12, TEXT, false);

        int i = 0;
        for (Category c : Category.values()) {
            int by = py + 40 + i * 24;
            boolean sel = search.isEmpty() && c == selected;
            boolean hover = in(mx, my, px + 6, by, SIDEW - 12, 20);
            if (sel) g.fill(px + 6, by, px + SIDEW - 6, by + 20, ROW_HOVER);
            else if (hover) g.fill(px + 6, by, px + SIDEW - 6, by + 20, ROW);
            if (sel) g.fill(px + 6, by, px + 8, by + 20, ACCENT);
            g.drawString(font, c.label, px + 16, by + 6, sel ? TEXT : DIM, false);
            i++;
        }
        g.drawString(font, "RShift: close", px + 12, py + H - 14, DIM, false);

        // search bar
        g.fill(cx(), py + 10, cx() + cw(), py + 30, ROW);
        if (searchFocus) g.fill(cx(), py + 29, cx() + cw(), py + 30, ACCENT);
        String shown = search.isEmpty() && !searchFocus ? "Search..." : search + (searchFocus && (System.currentTimeMillis() / 500) % 2 == 0 ? "_" : "");
        g.drawString(font, shown, cx() + 8, py + 16, search.isEmpty() ? DIM : TEXT, false);

        // content
        List<Row> rows = rows();
        clampScroll(rows);
        g.enableScissor(cx(), cy(), cx() + cw(), cy() + ch());
        for (Row r : rows) {
            int sy = cy() + r.y() - (int) scroll;
            if (sy + r.h() < cy() || sy > cy() + ch()) continue;
            drawRow(g, r, sy, mx, my);
        }
        g.disableScissor();
    }

    private void drawRow(GuiGraphics g, Row r, int sy, int mx, int my) {
        int x = cx(), w = cw();
        boolean hover = in(mx, my, x, sy, w, r.h()) && my >= cy() && my <= cy() + ch();
        switch (r.kind()) {
            case 0 -> {
                g.fill(x, sy, x + w, sy + r.h(), hover ? ROW_HOVER : ROW);
                g.drawString(font, r.m().name, x + 8, sy + 7, r.m().enabled ? TEXT : DIM, false);
                g.drawString(font, expanded.contains(r.m()) ? "v" : ">", x + w - 52, sy + 7, DIM, false);
                int tx = x + w - 34, ty = sy + 5;
                g.fill(tx, ty, tx + 26, ty + 12, r.m().enabled ? ACCENT : OFF);
                int kx = r.m().enabled ? tx + 16 : tx + 2;
                g.fill(kx, ty + 2, kx + 8, ty + 10, 0xFFFFFFFF);
            }
            case 1 -> {
                int sx = x + 14, sw = w - 14;
                g.fill(sx, sy, sx + sw, sy + r.h(), hover ? ROW_HOVER : ROW);
                Setting s = r.s();
                if (s instanceof Setting.Bool b) {
                    g.drawString(font, b.name, sx + 8, sy + 5, TEXT, false);
                    g.fill(sx + sw - 20, sy + 4, sx + sw - 8, sy + 14, b.value ? ACCENT : OFF);
                } else if (s instanceof Setting.Num n) {
                    double t = (n.value - n.min) / (n.max - n.min);
                    g.fill(sx, sy, sx + (int) (sw * t), sy + r.h(), 0x558B5CF6);
                    g.drawString(font, n.name, sx + 8, sy + 5, TEXT, false);
                    String v = n.step >= 1 ? String.valueOf(n.i()) : String.format("%.1f", n.value);
                    g.drawString(font, v, sx + sw - 8 - font.width(v), sy + 5, DIM, false);
                } else if (s instanceof Setting.Mode m) {
                    g.drawString(font, m.name, sx + 8, sy + 5, TEXT, false);
                    g.drawString(font, m.get(), sx + sw - 8 - font.width(m.get()), sy + 5, ACCENT, false);
                } else if (s instanceof Setting.Text t) {
                    g.drawString(font, t.name + " (edit in config)", sx + 8, sy + 5, TEXT, false);
                    String v = t.value.length() > 16 ? t.value.substring(0, 16) + ".." : t.value;
                    g.drawString(font, v, sx + sw - 8 - font.width(v), sy + 5, DIM, false);
                }
            }
            default -> {
                int sx = x + 14, sw = w - 14;
                g.fill(sx, sy, sx + sw, sy + r.h(), hover ? ROW_HOVER : ROW);
                g.drawString(font, r.m().hold ? "Hold key" : "Keybind", sx + 8, sy + 5, TEXT, false);
                String k = listening == r.m() ? "press a key..." : keyName(r.m().key);
                g.drawString(font, k, sx + sw - 8 - font.width(k), sy + 5, ACCENT, false);
            }
        }
    }

    private static String keyName(int key) {
        if (key < 0) return "None";
        return InputConstants.Type.KEYSYM.getOrCreate(key).getDisplayName().getString();
    }

    private static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    // ---- input ------------------------------------------------------------
    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x(), my = event.y();
        int button = event.button();
        listening = null;

        if (in(mx, my, cx(), py + 10, cw(), 20)) { searchFocus = true; return true; }
        searchFocus = false;

        int i = 0;
        for (Category c : Category.values()) {
            if (in(mx, my, px + 6, py + 40 + i * 24, SIDEW - 12, 20)) {
                selected = c; search = ""; scroll = 0; return true;
            }
            i++;
        }

        if (!in(mx, my, cx(), cy(), cw(), ch())) return super.mouseClicked(event, doubleClick);
        for (Row r : rows()) {
            int sy = cy() + r.y() - (int) scroll;
            int x = r.kind() == 0 ? cx() : cx() + 14;
            int w = r.kind() == 0 ? cw() : cw() - 14;
            if (!in(mx, my, x, sy, w, r.h())) continue;
            switch (r.kind()) {
                case 0 -> {
                    if (button == 0) r.m().toggle();
                    else if (button == 1) { if (!expanded.remove(r.m())) expanded.add(r.m()); }
                }
                case 1 -> {
                    Setting s = r.s();
                    if (s instanceof Setting.Bool b && button == 0) b.value = !b.value;
                    else if (s instanceof Setting.Mode m) m.cycle(button == 1 ? -1 : 1);
                    else if (s instanceof Setting.Num n && button == 0) { dragging = n; setFromMouse(n, mx); }
                }
                default -> { if (button == 0) listening = r.m(); }
            }
            return true;
        }
        return true;
    }

    private void setFromMouse(Setting.Num n, double mx) {
        int sx = cx() + 14, sw = cw() - 14;
        double t = Math.max(0, Math.min(1, (mx - sx) / sw));
        n.set(n.min + (n.max - n.min) * t);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (dragging != null) { setFromMouse(dragging, event.x()); return true; }
        return super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        dragging = null;
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        scroll -= sy * 20;
        clampScroll(rows());
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int key = event.key();
        if (listening != null) {
            if (key == 256) { /* escape: cancel */ }
            else if (key == 259 || key == 261) listening.key = -1; // backspace / delete: unbind
            else listening.key = key;
            listening = null;
            return true;
        }
        if (searchFocus) {
            if (key == 259 && !search.isEmpty()) { search = search.substring(0, search.length() - 1); scroll = 0; return true; }
            if (key == 256) { searchFocus = false; return true; }
        }
        if (key == ModuleManager.GUI_KEY && !searchFocus) { onClose(); return true; }
        return super.keyPressed(event);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        if (searchFocus && search.length() < 24) {
            search += new String(Character.toChars(event.codepoint()));
            scroll = 0;
            return true;
        }
        return super.charTyped(event);
    }
}

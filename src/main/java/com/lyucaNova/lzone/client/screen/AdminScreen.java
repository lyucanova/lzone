/*
 * LZone
 * Copyright (c) 2026 lyucaNova. MIT License.
 * https://github.com/lyucanova/lzone
 */
package com.lyucaNova.lzone.client.screen;

import com.lyucaNova.lzone.client.ClientState;
import com.lyucaNova.lzone.client.hud.Ui;
import com.lyucaNova.lzone.country.Countries;
import com.lyucaNova.lzone.country.Country;
import com.lyucaNova.lzone.network.AdminPacket;
import com.lyucaNova.lzone.network.AdminPacket.Action;
import com.lyucaNova.lzone.network.SyncPacket.RosterEntry;
import com.lyucaNova.lzone.network.SyncPacket.ZoneInfo;
import com.lyucaNova.lzone.team.Team;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class AdminScreen extends Screen {
    private static final int W = 360, H = 290;
    private float S = 1f;
    private static final int PLAYERS_PER_PAGE = 8;
    private static final int ZONES_PER_PAGE = 6;

    private static final int[] PALETTE = {0xE5484D, 0xFF7A45, 0xFFC53D, 0xA3E635, 0x3DD68C, 0x2DD4D4,
            0x3E9BFF, 0x1E5BD6, 0x7C5CFF, 0xE056C0, 0xFFFFFF, 0x8A8F98};
    private static final int SWATCH = 12, SWATCH_GAP = 3;

    private static final int GRID_COLS = 6, GRID_CW = 56, GRID_CH = 34, GRID_ROWS_VISIBLE = 4;

    private enum Tab {
        BATTLE("Бой"), PLAYERS("Игроки"), ZONES("Зоны");
        final String label;
        Tab(String label) { this.label = label; }
    }

    private Tab tab = Tab.BATTLE;
    private int x0, y0;

    private String picking = null;
    private int pickScroll = 0;

    private int playerPage = 0, zoneScroll = 0;
    private String selectedZone = null;
    private final List<PlayerInfo> players = new ArrayList<>();

    private EditBox stepBox, pointsBox, nameBox, ghostBox;
    private String ghostText = "";
    private final EditBox[] p1Box = new EditBox[3], p2Box = new EditBox[3];
    private String stepText = "5", pointsText = "1", nameText = "";
    private int captureMode = 0;
    private final String[] p1Text = {"", "", ""}, p2Text = {"", "", ""};

    public AdminScreen() {
        super(Component.literal("Планшет администратора"));
    }

    @Override
    protected void init() {
                S = Math.min(1f, Math.min((width - 16f) / W, (height - 16f) / H));
        x0 = Math.round((width / S - W) / 2f);
        y0 = Math.round((height / S - H) / 2f);
        if (ghostText.isEmpty()) ghostText = String.valueOf(ClientState.ghostSeconds);
        lastSignature = stateSignature();
        rebuild();
    }

    @Override
    public boolean isPauseScreen() { return false; }

    private int cy() { return y0 + 50; }

    private FlatButton btn(String label, int x, int y, int w, int h, Runnable action) {
        FlatButton b = new FlatButton(x, y, w, h, Component.literal(label), bt -> action.run());
        addRenderableWidget(b);
        return b;
    }

    private void saveFields() {
        if (stepBox != null) stepText = stepBox.getValue();
        if (pointsBox != null) pointsText = pointsBox.getValue();
        if (nameBox != null) nameText = nameBox.getValue();
        if (ghostBox != null) ghostText = ghostBox.getValue();
        for (int i = 0; i < 3; i++) {
            if (p1Box[i] != null) p1Text[i] = p1Box[i].getValue();
            if (p2Box[i] != null) p2Text[i] = p2Box[i].getValue();
        }
    }

    private void rebuild() {
        saveFields();
        clearWidgets();
        stepBox = pointsBox = nameBox = ghostBox = null;
        for (int i = 0; i < 3; i++) p1Box[i] = p2Box[i] = null;

        btn("X", x0 + W - 24, y0 + 3, 18, 16, this::onClose).accent(Ui.RED);

        if (picking != null) {
            btn("Назад", x0 + 10, y0 + H - 26, 70, 18, () -> { picking = null; rebuild(); });
            return;
        }

        Tab[] tabs = Tab.values();
        for (int i = 0; i < tabs.length; i++) {
            Tab t = tabs[i];
            btn(t.label, x0 + 10 + i * 88, y0 + 26, 84, 18, () -> { tab = t; rebuild(); }).selected(t == tab);
        }

        switch (tab) {
            case BATTLE -> buildBattle();
            case PLAYERS -> buildPlayers();
            case ZONES -> buildZones();
        }
    }

    private void buildBattle() {
        int cy = cy(), bw = (W - 20 - 6) / 2;
        btn(Ui.tr("lzone.ui.start"), x0 + 10, cy, bw, 22, () -> AdminPacket.send(Action.START, "", "")).accent(0xFF3DD68C);
        btn(Ui.tr("lzone.ui.stop"), x0 + 16 + bw, cy, bw, 22, () -> AdminPacket.send(Action.STOP, "", "")).accent(Ui.RED);

        btn(Ui.tr(ClientState.ghostEnabled ? "lzone.ui.ghost_on" : "lzone.ui.ghost_off"), x0 + 10, cy + 190, 150, 18,
                () -> sendGhost(!ClientState.ghostEnabled)).accent(ClientState.ghostEnabled ? 0xFF3DD68C : Ui.NEUTRAL);
        ghostBox = numberBox(x0 + 214, cy + 192, 40, ghostText, false);
        btn(Ui.tr("lzone.ui.apply"), x0 + 262, cy + 190, 88, 18, () -> sendGhost(ClientState.ghostEnabled));

        btn("Сменить", x0 + W - 80, cy + 36, 68, 20, () -> { picking = "red"; pickScroll = 0; rebuild(); }).accent(Ui.RED);
        btn("Сменить", x0 + W - 80, cy + 96, 68, 20, () -> { picking = "blue"; pickScroll = 0; rebuild(); }).accent(Ui.BLUE);
    }

    private void buildPlayers() {
        players.clear();
        var conn = Minecraft.getInstance().getConnection();
        if (conn != null) {
            players.addAll(conn.getOnlinePlayers());
            players.sort(Comparator.comparing(p -> p.getProfile().getName().toLowerCase()));
        }
        int pages = Math.max(1, (players.size() + PLAYERS_PER_PAGE - 1) / PLAYERS_PER_PAGE);
        playerPage = Math.max(0, Math.min(playerPage, pages - 1));

        int from = playerPage * PLAYERS_PER_PAGE;
        for (int i = 0; i < PLAYERS_PER_PAGE && from + i < players.size(); i++) {
            String uuid = players.get(from + i).getProfile().getId().toString();
            Team cur = teamOf(uuid);
            int y = cy() + i * 19;
            btn("К", x0 + W - 112, y, 32, 17, () -> AdminPacket.send(Action.SET_TEAM, uuid, "red")).accent(Ui.RED).selected(cur == Team.RED);
            btn("С", x0 + W - 76, y, 32, 17, () -> AdminPacket.send(Action.SET_TEAM, uuid, "blue")).accent(Ui.BLUE).selected(cur == Team.BLUE);
            btn("—", x0 + W - 40, y, 30, 17, () -> AdminPacket.send(Action.SET_TEAM, uuid, "none")).accent(Ui.NEUTRAL);
        }
        btn("<", x0 + 10, y0 + H - 24, 24, 16, () -> { playerPage--; rebuild(); });
        btn(">", x0 + 66, y0 + H - 24, 24, 16, () -> { playerPage++; rebuild(); });
        btn(Ui.tr("lzone.ui.randomize"), x0 + W - 130, y0 + H - 26, 120, 18, () -> AdminPacket.send(Action.RANDOMIZE_TEAMS, "", "")).accent(Ui.WARN);
    }

    private Team teamOf(String uuid) {
        for (RosterEntry r : ClientState.roster) if (r.uuid().equals(uuid)) return r.team();
        return Team.NONE;
    }

    private EditBox numberBox(int x, int y, int w, String value, boolean allowMinus) {
        EditBox box = new EditBox(font, x, y, w, 14, Component.empty());
        box.setMaxLength(8);
        box.setFilter(s -> s.matches(allowMinus ? "-?\\d*" : "\\d*"));
        box.setValue(value);
        addRenderableWidget(box);
        return box;
    }

    private void buildZones() {
        int cy = cy();
        List<ZoneInfo> zones = ClientState.zones;

        zoneScroll = Math.max(0, Math.min(zoneScroll, Math.max(0, zones.size() - ZONES_PER_PAGE)));
        for (int i = 0; i < ZONES_PER_PAGE && zoneScroll + i < zones.size(); i++) {
            ZoneInfo z = zones.get(zoneScroll + i);
            btn(Ui.fit("Зона " + z.name(), 92), x0 + 10, cy + i * 16, 100, 15, () -> selectZone(z)).selected(z.name().equals(selectedZone));
        }
        btn("^", x0 + 10, cy + 98, 48, 12, () -> { zoneScroll--; rebuild(); });
        btn("v", x0 + 62, cy + 98, 48, 12, () -> { zoneScroll++; rebuild(); });

        if (selectedZone != null) {
            stepBox = numberBox(x0 + 280, cy + 16, 44, stepText, false);
            pointsBox = numberBox(x0 + 280, cy + 34, 44, pointsText, false);
            btn("Применить", x0 + 120, cy + 54, 84, 16, this::applyZone).accent(0xFF3DD68C);
            btn("Удалить", x0 + 208, cy + 54, 62, 16, () -> {
                AdminPacket.send(Action.REMOVE_ZONE, selectedZone, "");
                selectedZone = null;
                rebuild();
            }).accent(Ui.RED);
            btn(Ui.tr("lzone.ui.give_flag"), x0 + 274, cy + 54, 76, 16, () -> AdminPacket.send(Action.GIVE_FLAG, selectedZone, "")).accent(Ui.WARN);
            btn(Ui.tr(captureMode == 1 ? "lzone.ui.mode_click" : "lzone.ui.mode_presence"), x0 + 120, cy + 72, 230, 16,
                    () -> { captureMode = 1 - captureMode; rebuild(); }).accent(Ui.BLUE);
        }

        nameBox = new EditBox(font, x0 + 90, cy + 116, 84, 14, Component.empty());
        nameBox.setMaxLength(16);
        nameBox.setFilter(s -> s.matches("[\\p{L}\\p{N}_-]*"));
        nameBox.setValue(nameText);
        addRenderableWidget(nameBox);

        for (int i = 0; i < 3; i++) {
            p1Box[i] = numberBox(x0 + 34 + i * 50, cy + 134, 46, p1Text[i], true);
            p2Box[i] = numberBox(x0 + 34 + i * 50, cy + 152, 46, p2Text[i], true);
        }
        btn("Я -> P1", x0 + 190, cy + 133, 58, 16, () -> fillFromPlayer(p1Box));
        btn("Я -> P2", x0 + 190, cy + 151, 58, 16, () -> fillFromPlayer(p2Box));
        btn("Создать зону", x0 + 10, cy + 172, 120, 20, this::createZone).accent(0xFF3DD68C);
    }

    private void selectZone(ZoneInfo z) {
        saveFields();
        selectedZone = z.name();
        stepText = String.valueOf(z.step());
        pointsText = String.valueOf(z.points());
        captureMode = z.mode();
        rebuild();
    }

    private void sendGhost(boolean on) {
        int secs;
        try { secs = Integer.parseInt(ghostBox != null ? ghostBox.getValue() : ghostText); }
        catch (NumberFormatException e) { secs = ClientState.ghostSeconds; }
        ghostText = String.valueOf(Math.max(5, Math.min(300, secs)));
        AdminPacket.send(Action.SET_GHOST, on ? "on" : "off", "", Math.max(5, Math.min(300, secs)));
    }

    private void applyZone() {
        try {
            AdminPacket.send(Action.UPDATE_ZONE, selectedZone, "",
                    Integer.parseInt(stepBox.getValue()), Integer.parseInt(pointsBox.getValue()), captureMode);
        } catch (NumberFormatException e) {
            toast("Введи числа в настройки зоны");
        }
    }

    private void fillFromPlayer(EditBox[] boxes) {
        var player = Minecraft.getInstance().player;
        if (player == null) return;
        BlockPos pos = player.blockPosition();
        boxes[0].setValue(String.valueOf(pos.getX()));
        boxes[1].setValue(String.valueOf(pos.getY()));
        boxes[2].setValue(String.valueOf(pos.getZ()));
    }

    private void createZone() {
        String name = nameBox.getValue();
        if (name.isEmpty()) { toast("Введи имя зоны"); return; }
        try {
            int[] v = new int[6];
            for (int i = 0; i < 3; i++) {
                v[i] = Integer.parseInt(p1Box[i].getValue());
                v[3 + i] = Integer.parseInt(p2Box[i].getValue());
            }
            AdminPacket.send(Action.CREATE_ZONE, name, "flag", v);
            nameBox.setValue("");
        } catch (NumberFormatException e) {
            toast("Заполни все 6 координат числами");
        }
    }

    private void toast(String text) {
        var p = Minecraft.getInstance().player;
        if (p != null) p.displayClientMessage(Component.literal(text), true);
    }

    @Override
    public void render(GuiGraphics g, int rawMouseX, int rawMouseY, float partialTick) {
        renderBackground(g);
        int mouseX = Math.round(rawMouseX / S), mouseY = Math.round(rawMouseY / S);
        g.pose().pushPose();
        g.pose().scale(S, S, 1f);
        Ui.panel(g, x0, y0, W, H);
        g.fill(x0 + 1, y0 + 1, x0 + W - 1, y0 + 22, 0x40000000);
        Ui.text(g, "ПЛАНШЕТ АДМИНИСТРАТОРА", x0 + 10, y0 + 7, Ui.WHITE);

        if (picking != null) {
            drawPicker(g, mouseX, mouseY);
        } else {
            switch (tab) {
                case BATTLE -> drawBattle(g);
                case PLAYERS -> drawPlayers(g);
                case ZONES -> drawZones(g);
            }
        }
        super.render(g, mouseX, mouseY, partialTick);
        g.pose().popPose();
    }

    @Override
    public void tick() {
        for (var child : children()) if (child instanceof EditBox e) e.tick();
        int sig = stateSignature();
        if (sig != lastSignature) {
            lastSignature = sig;
            if (picking == null) rebuild();
        }
    }

    private int lastSignature = 0;

    private int stateSignature() {
        int h = ClientState.ghostEnabled ? 1 : 0;
        h = h * 31 + ClientState.ghostSeconds;
        for (RosterEntry r : ClientState.roster) h = h * 31 + r.uuid().hashCode() * 7 + r.team().ordinal();
        for (ZoneInfo z : ClientState.zones) h = h * 31 + z.name().hashCode() * 5 + z.mode() * 3 + z.step() * 11 + z.points();
        return h;
    }

    private void drawBattle(GuiGraphics g) {
        int cy = cy();
        sideCard(g, "КРАСНЫЕ", ClientState.redCountry, cy + 30, Ui.RED, ClientState.redColor);
        sideCard(g, "СИНИЕ", ClientState.blueCountry, cy + 90, Ui.BLUE, ClientState.blueColor);

        String status = ClientState.running ? "Бой идёт" : "Бой не идёт";
        Ui.text(g, status + "  ·  " + ClientState.redScore + " : " + ClientState.blueScore
                + "  ·  " + Ui.time(ClientState.elapsedSeconds) + "  ·  зон: " + ClientState.zones.size(), x0 + 12, cy + 154, Ui.WHITE);
        Ui.wrapped(g, Ui.tr("lzone.ui.battle_hint") + " " + Ui.tr("lzone.ui.color_hint"), x0 + 12, cy + 166, W - 24, Ui.DIM);
        Ui.text(g, Ui.tr("lzone.ui.ghost_secs"), x0 + 166, cy + 195, Ui.DIM);
        Ui.wrapped(g, Ui.tr("lzone.ui.ghost_hint"), x0 + 12, cy + 214, W - 24, Ui.DIM);
    }

    private int swatchX(int i) { return x0 + 82 + i * (SWATCH + SWATCH_GAP); }
    private int swatchY(boolean red) { return cy() + (red ? 30 : 90) + 40; }

    private void sideCard(GuiGraphics g, String title, String countryId, int y, int color, int currentRgb) {
        Ui.rounded(g, x0 + 10, y, W - 20, 56, 0x55000000);
        g.fill(x0 + 11, y + 1, x0 + 14, y + 55, color);
        for (int i = 0; i < PALETTE.length; i++) {
            int sx = swatchX(i), sy = y + 40;
            g.fill(sx, sy, sx + SWATCH, sy + SWATCH, 0xFF000000 | PALETTE[i]);
            if (PALETTE[i] == currentRgb) g.renderOutline(sx - 2, sy - 2, SWATCH + 4, SWATCH + 4, Ui.WHITE);
            else g.renderOutline(sx, sy, SWATCH, SWATCH, 0x66000000);
        }
        Ui.flag(g, countryId, x0 + 22, y + 8, 48);
        Country c = Countries.get(countryId);
        Ui.text(g, title, x0 + 82, y + 10, color);
        Ui.textScaled(g, c == null ? "—" : c.name(), x0 + 82, y + 24, Ui.WHITE, 1.4f);
    }

    private void drawPlayers(GuiGraphics g) {
        int from = playerPage * PLAYERS_PER_PAGE;
        if (players.isEmpty()) Ui.text(g, "Игроков нет", x0 + 12, cy() + 4, Ui.DIM);
        for (int i = 0; i < PLAYERS_PER_PAGE && from + i < players.size(); i++) {
            PlayerInfo info = players.get(from + i);
            Team team = teamOf(info.getProfile().getId().toString());
            int y = cy() + i * 19;
            Ui.rounded(g, x0 + 10, y, W - 130, 17, 0x44000000);
            g.fill(x0 + 11, y + 1, x0 + 13, y + 16, team == Team.NONE ? 0x33FFFFFF : Ui.teamColor(team));
            Ui.text(g, info.getProfile().getName(), x0 + 18, y + 5, Ui.WHITE);
            if (team != Team.NONE) {
                String cid = team == Team.RED ? ClientState.redCountry : ClientState.blueCountry;
                Ui.flag(g, cid, x0 + 140, y + 3, 15);
                Ui.text(g, Ui.teamName(team), x0 + 160, y + 5, Ui.teamColor(team));
            }
        }
        int pages = Math.max(1, (players.size() + PLAYERS_PER_PAGE - 1) / PLAYERS_PER_PAGE);
        Ui.text(g, (playerPage + 1) + " / " + pages, x0 + 40, y0 + H - 20, Ui.DIM);
        Ui.text(g, Ui.tr("lzone.ui.teams_hint"), x0 + 100, y0 + H - 20, Ui.DIM);
    }

    private void drawZones(GuiGraphics g) {
        int cy = cy();
        if (ClientState.zones.isEmpty()) Ui.text(g, "Зон пока нет", x0 + 12, cy + 4, Ui.DIM);

        ZoneInfo z = null;
        for (ZoneInfo zi : ClientState.zones) if (zi.name().equals(selectedZone)) z = zi;
        if (z != null) {
            String owner = z.owner() == Team.NONE ? "нейтральная" : Ui.teamName(z.owner());
            Ui.text(g, "Зона " + z.name() + " · " + owner + " · " + Math.abs(z.control()) + "%", x0 + 120, cy + 2, Ui.zoneColor(z));
            Ui.text(g, "Захват/игрок/сек:", x0 + 120, cy + 19, Ui.WHITE);
            Ui.text(g, "Очки в секунду:", x0 + 120, cy + 37, Ui.WHITE);
            Ui.text(g, String.format("%.0f,%.0f,%.0f → %.0f,%.0f,%.0f", z.minX(), z.minY(), z.minZ(), z.maxX() - 1, z.maxY() - 1, z.maxZ() - 1),
                    x0 + 120, cy + 92, Ui.DIM);
            Ui.centerBar(g, x0 + 120, cy + 103, 230, 5, z.control());
        } else if (!ClientState.zones.isEmpty()) {
            Ui.text(g, "Выбери зону слева", x0 + 120, cy + 4, Ui.DIM);
        }

        g.fill(x0 + 10, cy + 110, x0 + W - 10, cy + 111, 0x30FFFFFF);
        Ui.text(g, "Новая зона", x0 + 10, cy + 119, Ui.WHITE);
        Ui.text(g, "P1", x0 + 10, cy + 137, Ui.DIM);
        Ui.text(g, "P2", x0 + 10, cy + 155, Ui.DIM);
        Ui.text(g, "Координаты X, Y, Z в блоках.", x0 + 256, cy + 137, Ui.DIM);
        Ui.text(g, "Крайние блоки входят", x0 + 256, cy + 147, Ui.DIM);
        Ui.text(g, "в зону.", x0 + 256, cy + 157, Ui.DIM);
    }

    private int gridX() { return x0 + (W - GRID_COLS * GRID_CW) / 2; }
    private int gridY() { return y0 + 50; }
    private int maxPickScroll() { return Math.max(0, (Countries.ALL.size() + GRID_COLS - 1) / GRID_COLS - GRID_ROWS_VISIBLE); }

    private void drawPicker(GuiGraphics g, int mx, int my) {
        boolean red = picking.equals("red");
        String current = red ? ClientState.redCountry : ClientState.blueCountry;
        Ui.text(g, "Выбери страну: " + (red ? "красные" : "синие"), x0 + 10, y0 + 30, red ? Ui.RED : Ui.BLUE);

        for (int row = 0; row < GRID_ROWS_VISIBLE; row++) {
            for (int col = 0; col < GRID_COLS; col++) {
                int idx = (pickScroll + row) * GRID_COLS + col;
                if (idx >= Countries.ALL.size()) continue;
                Country c = Countries.ALL.get(idx);
                int cx = gridX() + col * GRID_CW, cyy = gridY() + row * GRID_CH;
                boolean hover = mx >= cx && mx < cx + GRID_CW && my >= cyy && my < cyy + GRID_CH;
                boolean sel = c.id().equals(current);
                if (sel || hover) Ui.rounded(g, cx + 1, cyy + 1, GRID_CW - 2, GRID_CH - 2, sel ? Ui.alpha(red ? Ui.RED : Ui.BLUE, 0x80) : 0x40FFFFFF);
                Ui.flag(g, c.id(), cx + (GRID_CW - 30) / 2, cyy + 3, 30);
                String name = c.name();
                float scale = 0.7f;
                int tw = Ui.widthScaled(name, scale);
                Ui.textScaled(g, name, cx + (GRID_CW - tw) / 2, cyy + 25, Ui.WHITE, scale);
            }
        }
        Ui.text(g, "Колесо мыши — прокрутка · " + (pickScroll + 1) + "/" + (maxPickScroll() + 1), x0 + 90, y0 + H - 22, Ui.DIM);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        mx /= S;
        my /= S;
        if (picking == null && tab == Tab.BATTLE) {
            for (int side = 0; side < 2; side++) {
                boolean red = side == 0;
                for (int i = 0; i < PALETTE.length; i++) {
                    int sx = swatchX(i), sy = swatchY(red);
                    if (mx >= sx && mx < sx + SWATCH && my >= sy && my < sy + SWATCH) {
                        AdminPacket.send(Action.SET_COLOR, red ? "red" : "blue", "", PALETTE[i]);
                        return true;
                    }
                }
            }
        }
        if (picking != null) {
            int col = (int) Math.floor((mx - gridX()) / GRID_CW), row = (int) Math.floor((my - gridY()) / GRID_CH);
            if (mx >= gridX() && my >= gridY() && col >= 0 && col < GRID_COLS && row >= 0 && row < GRID_ROWS_VISIBLE) {
                int idx = (pickScroll + row) * GRID_COLS + col;
                if (idx < Countries.ALL.size()) {
                    AdminPacket.send(Action.SET_COUNTRY, picking, Countries.ALL.get(idx).id());
                    picking = null;
                    rebuild();
                    return true;
                }
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        return super.mouseReleased(mx / S, my / S, button);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        return super.mouseDragged(mx / S, my / S, button, dx / S, dy / S);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        mx /= S;
        my /= S;
        if (picking != null) {
            pickScroll = Math.max(0, Math.min(maxPickScroll(), pickScroll + (delta > 0 ? -1 : 1)));
            return true;
        }
        if (tab == Tab.ZONES && mx < x0 + 116) { zoneScroll += delta > 0 ? -1 : 1; rebuild(); return true; }
        return super.mouseScrolled(mx, my, delta);
    }
}

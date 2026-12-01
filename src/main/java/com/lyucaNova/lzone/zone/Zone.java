/*
 * LZone
 * Copyright (c) 2026 lyucaNova. MIT License.
 * https://github.com/lyucanova/lzone
 */
package com.lyucaNova.lzone.zone;

import com.lyucaNova.lzone.team.Team;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;

public class Zone {
    public static final int MAX_CONTROL = 100;
    public static final int MODE_PRESENCE = 0;
    public static final int MODE_CLICK = 1;

    private final String name;
    private final ResourceLocation dimension;
    private AABB box;
    private int control = 0;
    private Team owner = Team.NONE;
    private boolean contested = false;
    private int captureStep = 5;
    private int points = 1;
    private int captureMode = MODE_PRESENCE;
    private net.minecraft.core.BlockPos flagPos;

    public Zone(String name, ResourceLocation dimension, AABB box) {
        this.name = name;
        this.dimension = dimension;
        this.box = box;
    }

    public boolean resizeFace(int face, int delta) {
        double[] v = {box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ};
        int axis = face / 2;
        boolean isMax = face % 2 == 1;
        if (isMax) v[3 + axis] += delta; else v[axis] -= delta;
        double size = v[3 + axis] - v[axis];
        if (size < 1.0 || size > 512.0) return false;
        box = new AABB(v[0], v[1], v[2], v[3], v[4], v[5]);
        return true;
    }

    public boolean contains(ServerPlayer player) {
        return player.level().dimension().location().equals(dimension)
                && box.contains(player.position());
    }

    public boolean applyCapture(Team team, int amount) {
        Team before = owner;
        if (team == Team.RED) {
            control = Math.min(MAX_CONTROL, control + amount);
        } else if (team == Team.BLUE) {
            control = Math.max(-MAX_CONTROL, control - amount);
        }
        updateOwner();
        return owner != before;
    }

    public boolean setControlRaw(int value) {
        Team before = owner;
        control = Math.max(-MAX_CONTROL, Math.min(MAX_CONTROL, value));
        updateOwner();
        return owner != before;
    }

    public void restore(int control, Team owner) {
        this.control = control;
        this.owner = owner;
    }

    public boolean captureFully(Team team) {
        Team before = owner;
        control = team == Team.RED ? MAX_CONTROL : team == Team.BLUE ? -MAX_CONTROL : 0;
        updateOwner();
        return owner != before;
    }

    private void updateOwner() {
        if (control == MAX_CONTROL) {
            owner = Team.RED;
        } else if (control == -MAX_CONTROL) {
            owner = Team.BLUE;
        } else if (owner == Team.RED && control <= 0) {
            owner = Team.NONE;
        } else if (owner == Team.BLUE && control >= 0) {
            owner = Team.NONE;
        }
    }

    public void reset() {
        control = 0;
        owner = Team.NONE;
        contested = false;
    }

    public int getCaptureStep() { return captureStep; }
    public void setCaptureStep(int captureStep) { this.captureStep = captureStep; }
    public int getCaptureMode() { return captureMode; }
    public void setCaptureMode(int mode) { this.captureMode = mode == MODE_CLICK ? MODE_CLICK : MODE_PRESENCE; }
    public net.minecraft.core.BlockPos getFlagPos() { return flagPos; }
    public void setFlagPos(net.minecraft.core.BlockPos pos) { this.flagPos = pos; }

    public boolean containsPos(net.minecraft.resources.ResourceLocation dim, net.minecraft.core.BlockPos pos) {
        return dimension.equals(dim) && box.contains(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
    }

    public int getPoints() { return points; }
    public void setPoints(int points) { this.points = points; }

    public String getName() { return name; }
    public ResourceLocation getDimension() { return dimension; }
    public AABB getBox() { return box; }
    public int getControl() { return control; }
    public Team getOwner() { return owner; }
    public boolean isContested() { return contested; }
    public void setContested(boolean contested) { this.contested = contested; }
}

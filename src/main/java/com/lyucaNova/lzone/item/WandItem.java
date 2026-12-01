/*
 * LZone
 * Copyright (c) 2026 lyucaNova. MIT License.
 * https://github.com/lyucanova/lzone
 */
package com.lyucaNova.lzone.item;

import com.lyucaNova.lzone.block.ModBlocks;
import com.lyucaNova.lzone.client.ClientHooks;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class WandItem extends Item {
    public static final int MODE_CORNERS = 0, MODE_CENTER = 1;
    public static final int CENTER_HALF = 4, CENTER_HEIGHT = 8;

    public WandItem(Properties properties) {
        super(properties);
    }

    public static int getMode(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null ? MODE_CORNERS : tag.getInt("mode");
    }

    @Nullable
    public static int[] getPoint(ItemStack stack, String key) {
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(key)) return null;
        int[] v = tag.getIntArray(key);
        return v.length == 3 ? v : null;
    }

    private static void setPoint(ItemStack stack, String key, BlockPos pos) {
        CompoundTag tag = stack.getOrCreateTag();
        tag.putIntArray(key, new int[]{pos.getX(), pos.getY(), pos.getZ()});
        tag.remove("sel");
    }

    @Nullable
    public static int[] cornersOf(ItemStack stack) {
        CompoundTag t = stack.getTag();
        if (t != null && t.contains("sel")) {
            int[] sel = t.getIntArray("sel");
            if (sel.length == 6) return sel;
        }
        if (getMode(stack) == MODE_CORNERS) {
            int[] a = getPoint(stack, "p1"), b = getPoint(stack, "p2");
            return (a == null || b == null) ? null : new int[]{a[0], a[1], a[2], b[0], b[1], b[2]};
        }
        int[] c = getPoint(stack, "c");
        return c == null ? null : centerBox(c[0], c[1], c[2]);
    }

    public static int[] centerBox(int x, int y, int z) {
        return new int[]{x - CENTER_HALF, y, z - CENTER_HALF, x + CENTER_HALF, y + CENTER_HEIGHT - 1, z + CENTER_HALF};
    }

    public static boolean resizeSelection(ItemStack stack, int face, int delta) {
        int[] c = cornersOf(stack);
        if (c == null) return false;
        int[] v = {Math.min(c[0], c[3]), Math.min(c[1], c[4]), Math.min(c[2], c[5]),
                Math.max(c[0], c[3]), Math.max(c[1], c[4]), Math.max(c[2], c[5])};
        int axis = face / 2;
        if (face % 2 == 1) v[3 + axis] += delta; else v[axis] -= delta;
        int size = v[3 + axis] - v[axis] + 1;
        if (size < 1 || size > 512) return false;
        stack.getOrCreateTag().putIntArray("sel", v);
        return true;
    }

    public static void clearSelection(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null) return;
        tag.remove("p1");
        tag.remove("p2");
        tag.remove("c");
        tag.remove("sel");
    }

    public static void setFirstPoint(ItemStack stack, BlockPos pos, Player player) {
        if (getMode(stack) != MODE_CORNERS) return;
        setPoint(stack, "p1", pos);
        player.displayClientMessage(Component.literal("Точка 1: " + pos.getX() + " " + pos.getY() + " " + pos.getZ()), true);
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Player player = ctx.getPlayer();
        Level level = ctx.getLevel();
        if (player == null || !player.hasPermissions(2)) return InteractionResult.PASS;

        ItemStack stack = ctx.getItemInHand();
        BlockPos pos = ctx.getClickedPos();

        if (getMode(stack) == MODE_CORNERS) {
            if (!level.isClientSide) {
                setPoint(stack, "p2", pos);
                player.displayClientMessage(Component.literal("Точка 2: " + pos.getX() + " " + pos.getY() + " " + pos.getZ()), true);
            }
        } else if (level.getBlockState(pos).is(ModBlocks.ZONE_MARKER.get())) {
            if (!level.isClientSide) {
                setPoint(stack, "c", pos);
            } else {
                int[] box = centerBox(pos.getX(), pos.getY(), pos.getZ());
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHooks.openWandName(box, true));
            }
        } else if (level.isClientSide) {
            player.displayClientMessage(Component.literal("В режиме «Центр» кликай по Маркеру зоны"), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!player.hasPermissions(2)) {
            if (level.isClientSide) player.displayClientMessage(Component.literal("Палочка только для администраторов"), true);
            return InteractionResultHolder.pass(stack);
        }

        if (player.isShiftKeyDown()) {
            if (!level.isClientSide) {
                int next = getMode(stack) == MODE_CORNERS ? MODE_CENTER : MODE_CORNERS;
                stack.getOrCreateTag().putInt("mode", next);
                stack.getOrCreateTag().remove("sel");
                player.displayClientMessage(Component.literal(next == MODE_CORNERS
                        ? "Режим: УГЛЫ (ЛКМ — точка 1, ПКМ — точка 2)"
                        : "Режим: ЦЕНТР (ПКМ по Маркеру зоны)"), true);
            }
        } else if (level.isClientSide) {
            int[] box = cornersOf(stack);
            if (box == null) {
                player.displayClientMessage(Component.literal("Сначала выдели территорию (см. подсказку в описании палочки)"), true);
            } else {
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHooks.openWandName(box, getMode(stack) == MODE_CENTER));
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.literal("Режим: " + (getMode(stack) == MODE_CORNERS ? "Углы" : "Центр (маркер)")));
        tip.add(Component.literal("Углы: ЛКМ — точка 1, ПКМ по блоку — точка 2"));
        tip.add(Component.literal("Центр: ПКМ по Маркеру зоны"));
        tip.add(Component.literal("ПКМ по воздуху — назвать и создать зону"));
        tip.add(Component.literal("Shift + ПКМ по воздуху — сменить режим"));
        tip.add(Component.literal("Shift + колесо у границы зоны — ±1 блок"));
    }
}

package com.sca.xenon.bench;

import com.mojang.authlib.GameProfile;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.world.entity.Entity;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class FakeCrowd {

    private static final int ID_BASE = 900_000;

    private static final boolean NEAR =
            Boolean.parseBoolean(System.getProperty("xenon.bench.near", "false"));

    private static final double COLUMN_SPACING = 2.0;
    private static final double ROW_SPACING = NEAR ? 1.5 : 3.0;
    private static final double NEAR_Z = NEAR ? 6.0 : 12.0;
    private static final int MIN_COLUMNS = 3;

    private static final boolean GEAR =
            Boolean.parseBoolean(System.getProperty("xenon.bench.gear", "false"));

    private static final List<RemotePlayer> SPAWNED = new ArrayList<>();
    private static double originX, originY, originZ;
    private static int ticks;

    private static boolean frozen;

    private FakeCrowd() {
    }

    public static int size() {
        return SPAWNED.size();
    }

    public static void setFrozen(boolean value) {
        frozen = value;
    }

    public static void anchor() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return;
        originX = player.getX();
        originY = player.getY();
        originZ = player.getZ();
        pinCamera();
    }

    public static void pinCamera() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return;
        player.setPos(originX, originY, originZ);
        player.setDeltaMovement(0.0, 0.0, 0.0);
        player.xo = originX;
        player.yo = originY;
        player.zo = originZ;
        player.setYRot(0.0F);
        player.yRotO = 0.0F;
        player.setXRot(0.0F);
        player.xRotO = 0.0F;
        player.setYHeadRot(0.0F);
        player.yHeadRotO = 0.0F;
        player.setYBodyRot(0.0F);
        player.yBodyRotO = 0.0F;
    }

    public static void spawn(int count) {
        clear();
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        LocalPlayer player = mc.player;
        if (level == null || player == null || count <= 0) return;

        pinCamera();

        int cols = columnsFor(count);
        for (int i = 0; i < count; i++) {
            int col = i % cols;
            int row = i / cols;
            double x = originX + (col - (cols - 1) / 2.0) * COLUMN_SPACING;
            double z = originZ + NEAR_Z + row * ROW_SPACING;

            GameProfile profile = new GameProfile(
                    UUID.nameUUIDFromBytes(("xenon-bench-" + i).getBytes()), "Bench" + i);
            RemotePlayer fake = new RemotePlayer(level, profile);
            fake.setId(ID_BASE + i);
            fake.snapTo(x, originY, z, 180.0F, 0.0F);
            fake.setYHeadRot(180.0F);
            ((SyntheticSkinHolder) fake).xenon$setSyntheticSkin(SyntheticSkins.get(i));
            if (GEAR) {
                CrowdGear.equip(fake, i, level.registryAccess());
            }
            level.addEntity(fake);
            SPAWNED.add(fake);
        }
        ticks = 0;
    }

    public static void resetPhase() {
        ticks = 0;
    }

    public static void clear() {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level != null) {
            for (RemotePlayer fake : SPAWNED) {
                level.removeEntity(fake.getId(), Entity.RemovalReason.DISCARDED);
            }
        }
        SPAWNED.clear();
    }

    public static void tick() {
        pinCamera();
        if (frozen || SPAWNED.isEmpty()) return;
        ticks++;
        int cols = columnsFor(SPAWNED.size());
        for (int i = 0; i < SPAWNED.size(); i++) {
            RemotePlayer fake = SPAWNED.get(i);
            int col = i % cols;
            int row = i / cols;
            double baseX = originX + (col - (cols - 1) / 2.0) * COLUMN_SPACING;
            double baseZ = originZ + NEAR_Z + row * ROW_SPACING;
            double phase = (ticks + i * 7) * 0.15;
            fake.setPos(baseX + Math.cos(phase) * 0.35, originY, baseZ + Math.sin(phase) * 0.35);
            fake.setYRot((float) (180.0 + Math.sin(phase) * 20.0));
            fake.setYHeadRot(fake.getYRot());
        }
    }

    private static int columnsFor(int count) {
        if (NEAR) return Math.max(MIN_COLUMNS, (int) Math.ceil(Math.sqrt(count)));
        return Math.max(MIN_COLUMNS, (int) Math.ceil(Math.sqrt(count / 3.0)));
    }
}

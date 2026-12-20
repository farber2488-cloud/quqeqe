package com.quickmine;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Server-side logic: vein mining, tree chopping and fast building.
 * Hold SHIFT (sneak) to get the normal vanilla behaviour for a single action.
 */
@EventBusSubscriber(modid = QuickMine.MODID)
public final class ServerEvents {
    private static final Map<UUID, Settings> PLAYER_SETTINGS = new ConcurrentHashMap<>();

    /** Guards against our own block breaking triggering the break event again. */
    private static boolean processing = false;

    private ServerEvents() {
    }

    // ------------------------------------------------------------------ settings

    public static void handleSettings(SettingsPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            Settings s = new Settings();
            s.veinMining = payload.veinMining();
            s.treeChopping = payload.treeChopping();
            s.maxBlocks = Math.max(1, Math.min(payload.maxBlocks(), Config.MAX_BLOCKS.getAsInt()));
            s.fastBuild = payload.fastBuild();
            s.piece = Math.floorMod(payload.piece(), BuildPiece.values().length);
            PLAYER_SETTINGS.put(context.player().getUUID(), s);
        });
    }

    private static Settings settingsOf(ServerPlayer player) {
        return PLAYER_SETTINGS.getOrDefault(player.getUUID(), new Settings());
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        PLAYER_SETTINGS.remove(event.getEntity().getUUID());
    }

    // ------------------------------------------------------------------ vein mining and tree chopping

    @SubscribeEvent
    public static void onBlockBreak(BreakBlockEvent event) {
        if (processing) return;
        if (!(event.getPlayer() instanceof ServerPlayer player) || player instanceof FakePlayer) return;
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        if (player.isShiftKeyDown()) return; // sneak = break only one block

        Settings settings = settingsOf(player);
        BlockState origin = event.getState();

        Predicate<BlockState> matcher;
        if (settings.treeChopping && origin.is(BlockTags.LOGS)) {
            matcher = state -> state.is(BlockTags.LOGS);
        } else if (settings.veinMining) {
            Block block = origin.getBlock();
            matcher = state -> state.is(block);
        } else {
            return;
        }

        // The origin block is broken by vanilla, so it already counts as one.
        int limit = Math.min(settings.maxBlocks, Config.MAX_BLOCKS.getAsInt()) - 1;
        if (limit <= 0) return;

        List<BlockPos> targets = floodFill(level, event.getPos().immutable(), matcher, limit);
        if (targets.isEmpty()) return;

        processing = true;
        try {
            for (BlockPos pos : targets) {
                ItemStack tool = player.getMainHandItem();
                if (!player.isCreative() && tool.isDamageableItem()
                        && tool.getDamageValue() >= tool.getMaxDamage() - 1) {
                    break; // never destroy the tool
                }
                BlockState state = level.getBlockState(pos);
                if (!matcher.test(state)) continue;
                if (state.getDestroySpeed(level, pos) < 0) continue; // unbreakable
                if (!player.isCreative() && !player.hasCorrectToolForDrops(state)) continue;
                player.gameMode.destroyBlock(pos);
            }
        } finally {
            processing = false;
        }
    }

    /** Breadth-first search over all 26 neighbours, so diagonal veins and branches are found too. */
    private static List<BlockPos> floodFill(ServerLevel level, BlockPos start, Predicate<BlockState> matcher, int limit) {
        Set<BlockPos> found = new LinkedHashSet<>();
        Set<BlockPos> visited = new HashSet<>();
        Deque<BlockPos> queue = new ArrayDeque<>();
        visited.add(start);
        queue.add(start);

        while (!queue.isEmpty() && found.size() < limit) {
            BlockPos current = queue.poll();
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        if (dx == 0 && dy == 0 && dz == 0) continue;
                        BlockPos next = current.offset(dx, dy, dz);
                        if (!visited.add(next)) continue;
                        if (!level.hasChunkAt(next)) continue;
                        if (!matcher.test(level.getBlockState(next))) continue;
                        found.add(next);
                        queue.add(next);
                        if (found.size() >= limit) return new ArrayList<>(found);
                    }
                }
            }
        }
        return new ArrayList<>(found);
    }

    // ------------------------------------------------------------------ fast building

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getHand() != InteractionHand.MAIN_HAND) return;
        if (!(event.getEntity() instanceof ServerPlayer player) || player instanceof FakePlayer) return;
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        if (player.isShiftKeyDown()) return; // sneak = normal single block placement / interaction

        Settings settings = settingsOf(player);
        if (!settings.fastBuild) return;

        ItemStack stack = event.getItemStack();
        if (!(stack.getItem() instanceof BlockItem blockItem)) return;

        BlockHitResult hit = event.getHitVec();
        BlockPos base = hit.getBlockPos().relative(hit.getDirection());
        BlockState toPlace = blockItem.getBlock().defaultBlockState();

        int placed = 0;
        for (BlockPos pos : BuildPiece.byIndex(settings.piece).shape(base, player.getDirection())) {
            if (!player.isCreative() && stack.isEmpty()) break;
            if (!level.isInWorldBounds(pos) || !level.mayInteract(player, pos)) continue;
            if (!level.getBlockState(pos).canBeReplaced()) continue;
            if (!toPlace.canSurvive(level, pos)) continue;
            if (!level.isUnobstructed(toPlace, pos, CollisionContext.of(player))) continue;

            level.setBlock(pos, toPlace, Block.UPDATE_ALL);
            if (!player.isCreative()) stack.shrink(1);
            placed++;
        }

        event.setCancellationResult(placed > 0 ? InteractionResult.SUCCESS : InteractionResult.FAIL);
        event.setCanceled(true);
    }
}

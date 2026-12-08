package com.lirxowo.supercube.paint;

import com.lirxowo.supercube.SuperCube;
import com.mojang.serialization.Codec;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

public final class PaintSavedData extends SavedData {
    private static final Codec<PaintSavedData> CODEC = PaintStroke.CODEC.listOf().xmap(PaintSavedData::new, PaintSavedData::allStrokes);
    private static final SavedDataType<PaintSavedData> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(SuperCube.MODID, "plasma_paint"), () -> new PaintSavedData(List.of()), CODEC);
    private final Long2ObjectOpenHashMap<PaintChunk> chunks = new Long2ObjectOpenHashMap<>();

    private PaintSavedData(List<PaintStroke> strokes) {
        for (PaintStroke stroke : strokes) {
            PaintChunk chunk = chunks.computeIfAbsent(ChunkPos.pack(stroke.pos()), ignored -> new PaintChunk());
            chunk.blocks.computeIfAbsent(stroke.pos().asLong(), ignored -> new ArrayList<>()).add(stroke);
            chunk.points += stroke.points().size();
        }
    }

    public static PaintSavedData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(TYPE);
    }

    public List<PaintStroke> chunk(ChunkPos pos) {
        PaintChunk chunk = chunks.get(pos.pack());
        return chunk == null ? List.of() : chunk.blocks.values().stream().flatMap(List::stream).toList();
    }

    public List<PaintStroke> block(BlockPos pos) {
        PaintChunk chunk = chunks.get(ChunkPos.pack(pos));
        return chunk == null ? List.of() : List.copyOf(chunk.blocks.getOrDefault(pos.asLong(), List.of()));
    }

    public boolean add(PaintStroke stroke, int pointLimit) {
        long chunkKey = ChunkPos.pack(stroke.pos());
        PaintChunk chunk = chunks.get(chunkKey);
        if (stroke.points().size() + (chunk == null ? 0 : chunk.points) > pointLimit) return false;
        if (chunk == null) {
            chunk = new PaintChunk();
            chunks.put(chunkKey, chunk);
        }
        List<PaintStroke> strokes = chunk.blocks.computeIfAbsent(stroke.pos().asLong(), ignored -> new ArrayList<>());
        if (strokes.size() >= PaintStroke.MAX_STROKES_PER_BLOCK) return false;
        strokes.add(stroke);
        chunk.points += stroke.points().size();
        setDirty();
        return true;
    }

    public boolean erase(BlockPos pos, Direction face) {
        long chunkKey = ChunkPos.pack(pos);
        PaintChunk chunk = chunks.get(chunkKey);
        if (chunk == null) return false;
        List<PaintStroke> strokes = chunk.blocks.get(pos.asLong());
        if (strokes == null) return false;
        boolean changed = false;
        var iterator = strokes.iterator();
        while (iterator.hasNext()) {
            PaintStroke stroke = iterator.next();
            if (stroke.face() == face) {
                chunk.points -= stroke.points().size();
                iterator.remove();
                changed = true;
            }
        }
        if (!changed) return false;
        if (strokes.isEmpty()) chunk.blocks.remove(pos.asLong());
        if (chunk.blocks.isEmpty()) chunks.remove(chunkKey);
        setDirty();
        return true;
    }

    public boolean removeBlock(BlockPos pos) {
        long chunkKey = ChunkPos.pack(pos);
        PaintChunk chunk = chunks.get(chunkKey);
        if (chunk == null) return false;
        List<PaintStroke> strokes = chunk.blocks.remove(pos.asLong());
        if (strokes == null) return false;
        for (PaintStroke stroke : strokes) chunk.points -= stroke.points().size();
        if (chunk.blocks.isEmpty()) chunks.remove(chunkKey);
        setDirty();
        return true;
    }

    public void prune(ServerLevel level, ChunkPos pos) {
        PaintChunk chunk = chunks.get(pos.pack());
        if (chunk == null) return;
        boolean changed = false;
        var blocks = chunk.blocks.long2ObjectEntrySet().iterator();
        while (blocks.hasNext()) {
            var block = blocks.next();
            var support = level.getBlockState(BlockPos.of(block.getLongKey()));
            var strokes = block.getValue().iterator();
            while (strokes.hasNext()) {
                PaintStroke stroke = strokes.next();
                if (stroke.support() != support) {
                    chunk.points -= stroke.points().size();
                    strokes.remove();
                    changed = true;
                }
            }
            if (block.getValue().isEmpty()) blocks.remove();
        }
        if (chunk.blocks.isEmpty()) chunks.remove(pos.pack());
        if (changed) setDirty();
    }

    private List<PaintStroke> allStrokes() {
        return chunks.values().stream().flatMap(chunk -> chunk.blocks.values().stream()).flatMap(List::stream).toList();
    }

    private static final class PaintChunk {
        private final Long2ObjectOpenHashMap<List<PaintStroke>> blocks = new Long2ObjectOpenHashMap<>();
        private int points;
    }
}

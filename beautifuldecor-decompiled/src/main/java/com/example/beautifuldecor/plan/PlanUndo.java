package com.example.beautifuldecor.plan;

import it.unimi.dsi.fastutil.longs.LongArrayList;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

final class PlanUndo {
   final ResourceKey<Level> dimension;
   final LongArrayList positions = new LongArrayList();
   final List<BlockState> states = new ArrayList<>();
   final Map<Integer, CompoundTag> blockEntities = new HashMap<>();
   final List<UUID> spawned = new ArrayList<>();

   PlanUndo(ResourceKey<Level> dimension) {
      this.dimension = dimension;
   }

   void record(BlockPos pos, BlockState old, CompoundTag blockEntity) {
      if (blockEntity != null) {
         this.blockEntities.put(this.states.size(), blockEntity);
      }

      this.positions.add(pos.m_121878_());
      this.states.add(old);
   }

   int size() {
      return this.states.size();
   }
}

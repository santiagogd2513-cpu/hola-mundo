package com.example.beautifuldecor.block.entity;

import com.example.beautifuldecor.block.LightSwitchBlock;
import com.example.beautifuldecor.block.ToggleBlock;
import com.example.beautifuldecor.init.ModBlockEntities;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class LightSwitchBlockEntity extends BlockEntity {
   private static final String ACTIVE_SWITCH_TAG = "beautifuldecor_active_light_switch";
   private static final int MAX_LINKED_LIGHTS = 64;
   private static final double MAX_LINK_DISTANCE_SQUARED = 4096.0;
   private final List<BlockPos> linkedLights = new ArrayList<>();

   public LightSwitchBlockEntity(BlockPos pos, BlockState state) {
      super((BlockEntityType)ModBlockEntities.LIGHT_SWITCH.get(), pos, state);
   }

   public List<BlockPos> linkedLightsView() {
      return Collections.unmodifiableList(this.linkedLights);
   }

   @Nullable
   public static BlockPos activeSwitch(Level level, Player player) {
      CompoundTag d = player.getPersistentData();
      if (!d.contains("beautifuldecor_active_light_switch", 10)) {
         return null;
      } else {
         CompoundTag sel = d.getCompound("beautifuldecor_active_light_switch");
         return sel.getString("Dimension").equals(level.dimension().location().toString()) ? BlockPos.of(sel.getLong("Position")) : null;
      }
   }

   public static void toggleLinkMode(Level level, BlockPos switchPos, Player player) {
      CompoundTag playerData = player.getPersistentData();
      if (isSelectedSwitch(playerData, level, switchPos)) {
         playerData.remove("beautifuldecor_active_light_switch");
         player.displayClientMessage(Component.translatable("message.beautifuldecor.light_switch.link_stopped"), true);
      } else {
         CompoundTag selected = new CompoundTag();
         selected.putString("Dimension", level.dimension().location().toString());
         selected.putLong("Position", switchPos.asLong());
         playerData.put("beautifuldecor_active_light_switch", selected);
         player.displayClientMessage(Component.translatable("message.beautifuldecor.light_switch.link_started"), true);
      }
   }

   private static boolean isSelectedSwitch(CompoundTag playerData, Level level, BlockPos switchPos) {
      if (!playerData.contains("beautifuldecor_active_light_switch", 10)) {
         return false;
      } else {
         CompoundTag selected = playerData.getCompound("beautifuldecor_active_light_switch");
         return selected.getString("Dimension").equals(level.dimension().location().toString())
            && BlockPos.of(selected.getLong("Position")).equals(switchPos);
      }
   }

   public static boolean tryLinkActiveSwitch(Level level, BlockPos lightPos, Player player) {
      if (level.isClientSide) {
         return false;
      } else {
         CompoundTag playerData = player.getPersistentData();
         if (!playerData.contains("beautifuldecor_active_light_switch", 10)) {
            return false;
         } else {
            CompoundTag selected = playerData.getCompound("beautifuldecor_active_light_switch");
            if (!selected.getString("Dimension").equals(level.dimension().location().toString())) {
               playerData.remove("beautifuldecor_active_light_switch");
               player.displayClientMessage(Component.translatable("message.beautifuldecor.light_switch.wrong_dimension"), true);
               return true;
            } else {
               BlockPos switchPos = BlockPos.of(selected.getLong("Position"));
               if (switchPos.distToCenterSqr(lightPos.getX() + 0.5, lightPos.getY() + 0.5, lightPos.getZ() + 0.5) > 4096.0) {
                  player.displayClientMessage(Component.translatable("message.beautifuldecor.light_switch.too_far"), true);
                  return true;
               } else if (!level.hasChunkAt(switchPos)) {
                  playerData.remove("beautifuldecor_active_light_switch");
                  player.displayClientMessage(Component.translatable("message.beautifuldecor.light_switch.switch_missing"), true);
                  return true;
               } else if (level.getBlockEntity(switchPos) instanceof LightSwitchBlockEntity lightSwitch) {
                  return lightSwitch.linkLight(lightPos, player);
               } else {
                  playerData.remove("beautifuldecor_active_light_switch");
                  player.displayClientMessage(Component.translatable("message.beautifuldecor.light_switch.switch_missing"), true);
                  return true;
               }
            }
         }
      }
   }

   private boolean linkLight(BlockPos lightPos, Player player) {
      BlockState lightState = this.level.getBlockState(lightPos);
      if (!(lightState.getBlock() instanceof ToggleBlock light && light.isSwitchableLight())) {
         return false;
      } else if (this.linkedLights.contains(lightPos)) {
         this.linkedLights.remove(lightPos);
         this.setChanged();
         player.displayClientMessage(Component.translatable("message.beautifuldecor.light_switch.light_unlinked", new Object[]{this.linkedLights.size()}), true);
         this.sparks(lightPos, ParticleTypes.SMOKE);
         return true;
      } else if (this.linkedLights.size() >= 64) {
         player.displayClientMessage(Component.translatable("message.beautifuldecor.light_switch.limit_reached", new Object[]{64}), true);
         return true;
      } else {
         this.linkedLights.add(lightPos.immutable());
         this.setChanged();
         player.displayClientMessage(Component.translatable("message.beautifuldecor.light_switch.light_linked", new Object[]{this.linkedLights.size()}), true);
         this.sparks(lightPos, ParticleTypes.HAPPY_VILLAGER);
         return true;
      }
   }

   private void sparks(BlockPos lightPos, SimpleParticleType type) {
      if (this.level instanceof ServerLevel sl) {
         sl.sendParticles(type, lightPos.getX() + 0.5, lightPos.getY() + 0.5, lightPos.getZ() + 0.5, 8, 0.3, 0.3, 0.3, 0.02);
      }
   }

   public boolean toggleLights() {
      boolean any = false;
      boolean hasLights = false;
      if (this.level != null) {
         for (BlockPos lightPos : this.linkedLights) {
            if (this.level.hasChunkAt(lightPos)) {
               BlockState s = this.level.getBlockState(lightPos);
               if (s.getBlock() instanceof ToggleBlock light && light.isSwitchableLight()) {
                  hasLights = true;
                  any |= s.getValue(ToggleBlock.OPEN);
               }
            }
         }
      }

      boolean turnOn = hasLights ? !any : !(Boolean)this.getBlockState().getValue(LightSwitchBlock.ON);
      this.setLinkedLightsOn(turnOn);
      return turnOn;
   }

   public void clearLinkedLights() {
      if (!this.linkedLights.isEmpty()) {
         this.linkedLights.clear();
         this.setChanged();
      }
   }

   public void setLinkedLightsOn(boolean turnOn) {
      if (this.level != null && !this.level.isClientSide) {
         boolean removedStaleLight = false;
         Iterator<BlockPos> iterator = this.linkedLights.iterator();

         while (iterator.hasNext()) {
            BlockPos lightPos = iterator.next();
            if (this.level.hasChunkAt(lightPos)) {
               BlockState lightState = this.level.getBlockState(lightPos);
               if (!(lightState.getBlock() instanceof ToggleBlock light && light.isSwitchableLight())) {
                  iterator.remove();
                  removedStaleLight = true;
               } else if ((Boolean)lightState.getValue(ToggleBlock.OPEN) != turnOn) {
                  this.level.setBlock(lightPos, (BlockState)lightState.setValue(ToggleBlock.OPEN, turnOn), 3);
               }
            }
         }

         if (removedStaleLight) {
            this.setChanged();
         }
      }
   }

   protected void saveAdditional(CompoundTag tag) {
      super.saveAdditional(tag);
      ListTag lights = new ListTag();

      for (BlockPos lightPos : this.linkedLights) {
         CompoundTag entry = new CompoundTag();
         entry.putLong("Position", lightPos.asLong());
         lights.add(entry);
      }

      tag.put("LinkedLights", lights);
   }

   public void load(CompoundTag tag) {
      super.load(tag);
      this.linkedLights.clear();
      ListTag lights = tag.getList("LinkedLights", 10);

      for (int index = 0; index < lights.size(); index++) {
         this.linkedLights.add(BlockPos.of(lights.getCompound(index).getLong("Position")));
      }
   }
}

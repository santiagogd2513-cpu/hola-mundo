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
      if (!d.m_128425_("beautifuldecor_active_light_switch", 10)) {
         return null;
      } else {
         CompoundTag sel = d.m_128469_("beautifuldecor_active_light_switch");
         return sel.m_128461_("Dimension").equals(level.m_46472_().m_135782_().toString()) ? BlockPos.m_122022_(sel.m_128454_("Position")) : null;
      }
   }

   public static void toggleLinkMode(Level level, BlockPos switchPos, Player player) {
      CompoundTag playerData = player.getPersistentData();
      if (isSelectedSwitch(playerData, level, switchPos)) {
         playerData.m_128473_("beautifuldecor_active_light_switch");
         player.m_5661_(Component.m_237115_("message.beautifuldecor.light_switch.link_stopped"), true);
      } else {
         CompoundTag selected = new CompoundTag();
         selected.m_128359_("Dimension", level.m_46472_().m_135782_().toString());
         selected.m_128356_("Position", switchPos.m_121878_());
         playerData.m_128365_("beautifuldecor_active_light_switch", selected);
         player.m_5661_(Component.m_237115_("message.beautifuldecor.light_switch.link_started"), true);
      }
   }

   private static boolean isSelectedSwitch(CompoundTag playerData, Level level, BlockPos switchPos) {
      if (!playerData.m_128425_("beautifuldecor_active_light_switch", 10)) {
         return false;
      } else {
         CompoundTag selected = playerData.m_128469_("beautifuldecor_active_light_switch");
         return selected.m_128461_("Dimension").equals(level.m_46472_().m_135782_().toString())
            && BlockPos.m_122022_(selected.m_128454_("Position")).equals(switchPos);
      }
   }

   public static boolean tryLinkActiveSwitch(Level level, BlockPos lightPos, Player player) {
      if (level.f_46443_) {
         return false;
      } else {
         CompoundTag playerData = player.getPersistentData();
         if (!playerData.m_128425_("beautifuldecor_active_light_switch", 10)) {
            return false;
         } else {
            CompoundTag selected = playerData.m_128469_("beautifuldecor_active_light_switch");
            if (!selected.m_128461_("Dimension").equals(level.m_46472_().m_135782_().toString())) {
               playerData.m_128473_("beautifuldecor_active_light_switch");
               player.m_5661_(Component.m_237115_("message.beautifuldecor.light_switch.wrong_dimension"), true);
               return true;
            } else {
               BlockPos switchPos = BlockPos.m_122022_(selected.m_128454_("Position"));
               if (switchPos.m_203198_(lightPos.m_123341_() + 0.5, lightPos.m_123342_() + 0.5, lightPos.m_123343_() + 0.5) > 4096.0) {
                  player.m_5661_(Component.m_237115_("message.beautifuldecor.light_switch.too_far"), true);
                  return true;
               } else if (!level.m_46805_(switchPos)) {
                  playerData.m_128473_("beautifuldecor_active_light_switch");
                  player.m_5661_(Component.m_237115_("message.beautifuldecor.light_switch.switch_missing"), true);
                  return true;
               } else if (level.m_7702_(switchPos) instanceof LightSwitchBlockEntity lightSwitch) {
                  return lightSwitch.linkLight(lightPos, player);
               } else {
                  playerData.m_128473_("beautifuldecor_active_light_switch");
                  player.m_5661_(Component.m_237115_("message.beautifuldecor.light_switch.switch_missing"), true);
                  return true;
               }
            }
         }
      }
   }

   private boolean linkLight(BlockPos lightPos, Player player) {
      BlockState lightState = this.f_58857_.m_8055_(lightPos);
      if (!(lightState.m_60734_() instanceof ToggleBlock light && light.isSwitchableLight())) {
         return false;
      } else if (this.linkedLights.contains(lightPos)) {
         this.linkedLights.remove(lightPos);
         this.m_6596_();
         player.m_5661_(Component.m_237110_("message.beautifuldecor.light_switch.light_unlinked", new Object[]{this.linkedLights.size()}), true);
         this.sparks(lightPos, ParticleTypes.f_123762_);
         return true;
      } else if (this.linkedLights.size() >= 64) {
         player.m_5661_(Component.m_237110_("message.beautifuldecor.light_switch.limit_reached", new Object[]{64}), true);
         return true;
      } else {
         this.linkedLights.add(lightPos.m_7949_());
         this.m_6596_();
         player.m_5661_(Component.m_237110_("message.beautifuldecor.light_switch.light_linked", new Object[]{this.linkedLights.size()}), true);
         this.sparks(lightPos, ParticleTypes.f_123748_);
         return true;
      }
   }

   private void sparks(BlockPos lightPos, SimpleParticleType type) {
      if (this.f_58857_ instanceof ServerLevel sl) {
         sl.m_8767_(type, lightPos.m_123341_() + 0.5, lightPos.m_123342_() + 0.5, lightPos.m_123343_() + 0.5, 8, 0.3, 0.3, 0.3, 0.02);
      }
   }

   public boolean toggleLights() {
      boolean any = false;
      boolean hasLights = false;
      if (this.f_58857_ != null) {
         for (BlockPos lightPos : this.linkedLights) {
            if (this.f_58857_.m_46805_(lightPos)) {
               BlockState s = this.f_58857_.m_8055_(lightPos);
               if (s.m_60734_() instanceof ToggleBlock light && light.isSwitchableLight()) {
                  hasLights = true;
                  any |= s.m_61143_(ToggleBlock.OPEN);
               }
            }
         }
      }

      boolean turnOn = hasLights ? !any : !(Boolean)this.m_58900_().m_61143_(LightSwitchBlock.ON);
      this.setLinkedLightsOn(turnOn);
      return turnOn;
   }

   public void clearLinkedLights() {
      if (!this.linkedLights.isEmpty()) {
         this.linkedLights.clear();
         this.m_6596_();
      }
   }

   public void setLinkedLightsOn(boolean turnOn) {
      if (this.f_58857_ != null && !this.f_58857_.f_46443_) {
         boolean removedStaleLight = false;
         Iterator<BlockPos> iterator = this.linkedLights.iterator();

         while (iterator.hasNext()) {
            BlockPos lightPos = iterator.next();
            if (this.f_58857_.m_46805_(lightPos)) {
               BlockState lightState = this.f_58857_.m_8055_(lightPos);
               if (!(lightState.m_60734_() instanceof ToggleBlock light && light.isSwitchableLight())) {
                  iterator.remove();
                  removedStaleLight = true;
               } else if ((Boolean)lightState.m_61143_(ToggleBlock.OPEN) != turnOn) {
                  this.f_58857_.m_7731_(lightPos, (BlockState)lightState.m_61124_(ToggleBlock.OPEN, turnOn), 3);
               }
            }
         }

         if (removedStaleLight) {
            this.m_6596_();
         }
      }
   }

   protected void m_183515_(CompoundTag tag) {
      super.m_183515_(tag);
      ListTag lights = new ListTag();

      for (BlockPos lightPos : this.linkedLights) {
         CompoundTag entry = new CompoundTag();
         entry.m_128356_("Position", lightPos.m_121878_());
         lights.add(entry);
      }

      tag.m_128365_("LinkedLights", lights);
   }

   public void m_142466_(CompoundTag tag) {
      super.m_142466_(tag);
      this.linkedLights.clear();
      ListTag lights = tag.m_128437_("LinkedLights", 10);

      for (int index = 0; index < lights.size(); index++) {
         this.linkedLights.add(BlockPos.m_122022_(lights.m_128728_(index).m_128454_("Position")));
      }
   }
}

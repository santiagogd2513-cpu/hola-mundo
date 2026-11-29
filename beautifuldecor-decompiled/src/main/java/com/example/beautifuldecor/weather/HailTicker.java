package com.example.beautifuldecor.weather;

import com.example.beautifuldecor.entity.VehicleEntity;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraftforge.event.TickEvent.LevelTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "beautifuldecor"
)
public final class HailTicker {
   private static final Random RNG = new Random();
   private static final int[] HAIL_ATTEMPTS = new int[]{0, 1, 3, 5};
   private static final int[] HAIL_MAX_LAYERS = new int[]{0, 1, 4, 8};

   private HailTicker() {
   }

   @SubscribeEvent
   public static void onLevelTick(LevelTickEvent event) {
      if (event.phase == Phase.END && !event.side.isClient() && event.level instanceof ServerLevel level) {
         int hail = WeatherState.server(level).hailLevel();
         if (hail != 0 && level.m_46467_() % 4L == 0L) {
            for (ServerPlayer player : level.m_6907_()) {
               BlockPos pos = player.m_20183_();
               if (level.m_45527_(pos)) {
                  boolean protectedByVehicle = player.m_20202_() instanceof VehicleEntity ve && ve.isEnclosed();
                  BlockState ground = level.m_8055_(pos.m_7495_());
                  int cover = 0;

                  for (int dx = -2; dx <= 2; dx++) {
                     for (int dz = -2; dz <= 2; dz++) {
                        if (!level.m_45527_(pos.m_7918_(dx, 0, dz))) {
                           cover++;
                        }
                     }
                  }

                  float volume = Mth.m_14036_(1.0F - cover / 25.0F, 0.1F, 1.0F) * (0.4F + 0.3F * hail);
                  float pitch = 0.85F + RNG.nextFloat() * 0.3F;
                  level.m_5594_(null, pos, ground.m_60827_().m_56778_(), SoundSource.WEATHER, volume, pitch);
                  if (!protectedByVehicle && hail >= 2) {
                     double chance = hail == 3 ? 0.05 : 0.015;
                     if (RNG.nextDouble() < chance) {
                        player.m_6469_(player.m_269291_().m_269264_(), hail == 3 ? 1.0F : 0.5F);
                     }
                  }
               }
            }

            if (level.m_46467_() % 40L == 0L) {
               accumulate(level, hail);
            }
         }
      }
   }

   public static void clearHailSnow(ServerLevel level) {
      for (ServerPlayer player : level.m_6907_()) {
         int cx = player.m_146903_();
         int cz = player.m_146907_();

         for (int dx = -24; dx <= 24; dx++) {
            for (int dz = -24; dz <= 24; dz++) {
               int x = cx + dx;
               int z = cz + dz;
               int y = level.m_6924_(Types.MOTION_BLOCKING, x, z) - 1;
               BlockPos pos = new BlockPos(x, y, z);
               BlockState state = level.m_8055_(pos);
               if (state.m_60713_(Blocks.f_50125_) && ((Biome)level.m_204166_(pos).m_203334_()).m_198906_(pos)) {
                  level.m_46597_(pos, Blocks.f_50016_.m_49966_());
               }
            }
         }
      }
   }

   private static void accumulate(ServerLevel level, int hail) {
      int attempts = HAIL_ATTEMPTS[hail];
      int maxLayers = HAIL_MAX_LAYERS[hail];

      for (ServerPlayer player : level.m_6907_()) {
         for (int i = 0; i < attempts; i++) {
            int x = player.m_146903_() + RNG.nextInt(17) - 8;
            int z = player.m_146907_() + RNG.nextInt(17) - 8;
            int y = level.m_6924_(Types.MOTION_BLOCKING, x, z);
            BlockPos pos = new BlockPos(x, y, z);
            BlockState state = level.m_8055_(pos);
            if (level.m_45527_(pos)) {
               if (state.m_60795_()) {
                  level.m_46597_(pos, Blocks.f_50125_.m_49966_());
               } else if (state.m_60713_(Blocks.f_50125_)) {
                  int layers = (Integer)state.m_61143_(SnowLayerBlock.f_56581_);
                  if (layers < maxLayers && RNG.nextBoolean()) {
                     level.m_46597_(pos, (BlockState)state.m_61124_(SnowLayerBlock.f_56581_, layers + 1));
                  }
               }
            }
         }
      }
   }
}

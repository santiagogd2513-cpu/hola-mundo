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
         if (hail != 0 && level.getGameTime() % 4L == 0L) {
            for (ServerPlayer player : level.players()) {
               BlockPos pos = player.blockPosition();
               if (level.canSeeSky(pos)) {
                  boolean protectedByVehicle = player.getVehicle() instanceof VehicleEntity ve && ve.isEnclosed();
                  BlockState ground = level.getBlockState(pos.below());
                  int cover = 0;

                  for (int dx = -2; dx <= 2; dx++) {
                     for (int dz = -2; dz <= 2; dz++) {
                        if (!level.canSeeSky(pos.offset(dx, 0, dz))) {
                           cover++;
                        }
                     }
                  }

                  float volume = Mth.clamp(1.0F - cover / 25.0F, 0.1F, 1.0F) * (0.4F + 0.3F * hail);
                  float pitch = 0.85F + RNG.nextFloat() * 0.3F;
                  level.playSound(null, pos, ground.getSoundType().getHitSound(), SoundSource.WEATHER, volume, pitch);
                  if (!protectedByVehicle && hail >= 2) {
                     double chance = hail == 3 ? 0.05 : 0.015;
                     if (RNG.nextDouble() < chance) {
                        player.hurt(player.damageSources().generic(), hail == 3 ? 1.0F : 0.5F);
                     }
                  }
               }
            }

            if (level.getGameTime() % 40L == 0L) {
               accumulate(level, hail);
            }
         }
      }
   }

   public static void clearHailSnow(ServerLevel level) {
      for (ServerPlayer player : level.players()) {
         int cx = player.getBlockX();
         int cz = player.getBlockZ();

         for (int dx = -24; dx <= 24; dx++) {
            for (int dz = -24; dz <= 24; dz++) {
               int x = cx + dx;
               int z = cz + dz;
               int y = level.getHeight(Types.MOTION_BLOCKING, x, z) - 1;
               BlockPos pos = new BlockPos(x, y, z);
               BlockState state = level.getBlockState(pos);
               if (state.is(Blocks.SNOW) && ((Biome)level.getBiome(pos).value()).warmEnoughToRain(pos)) {
                  level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
               }
            }
         }
      }
   }

   private static void accumulate(ServerLevel level, int hail) {
      int attempts = HAIL_ATTEMPTS[hail];
      int maxLayers = HAIL_MAX_LAYERS[hail];

      for (ServerPlayer player : level.players()) {
         for (int i = 0; i < attempts; i++) {
            int x = player.getBlockX() + RNG.nextInt(17) - 8;
            int z = player.getBlockZ() + RNG.nextInt(17) - 8;
            int y = level.getHeight(Types.MOTION_BLOCKING, x, z);
            BlockPos pos = new BlockPos(x, y, z);
            BlockState state = level.getBlockState(pos);
            if (level.canSeeSky(pos)) {
               if (state.isAir()) {
                  level.setBlockAndUpdate(pos, Blocks.SNOW.defaultBlockState());
               } else if (state.is(Blocks.SNOW)) {
                  int layers = (Integer)state.getValue(SnowLayerBlock.LAYERS);
                  if (layers < maxLayers && RNG.nextBoolean()) {
                     level.setBlockAndUpdate(pos, (BlockState)state.setValue(SnowLayerBlock.LAYERS, layers + 1));
                  }
               }
            }
         }
      }
   }
}

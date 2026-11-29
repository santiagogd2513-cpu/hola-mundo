package com.example.beautifuldecor.block;

import com.example.beautifuldecor.entity.VehicleLights;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class VehicleLightBlock extends Block {
   public static final IntegerProperty LEVEL = IntegerProperty.m_61631_("level", 1, 15);

   public VehicleLightBlock(Properties properties) {
      super(properties);
      this.m_49959_((BlockState)((BlockState)this.f_49792_.m_61090_()).m_61124_(LEVEL, 15));
   }

   protected void m_7926_(Builder<Block, BlockState> builder) {
      builder.m_61104_(new Property[]{LEVEL});
   }

   public RenderShape m_7514_(BlockState state) {
      return RenderShape.INVISIBLE;
   }

   public VoxelShape m_5940_(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return Shapes.m_83040_();
   }

   public VoxelShape m_5939_(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return Shapes.m_83040_();
   }

   public float m_7749_(BlockState state, BlockGetter level, BlockPos pos) {
      return 1.0F;
   }

   public boolean m_7420_(BlockState state, BlockGetter level, BlockPos pos) {
      return true;
   }

   public void m_6807_(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moving) {
      if (!level.f_46443_ && !state.m_60713_(oldState.m_60734_())) {
         level.m_186460_(pos, this, 40);
      }
   }

   public void m_213897_(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
      if (VehicleLights.isActive(level, pos)) {
         level.m_186460_(pos, this, 40);
      } else {
         level.m_7471_(pos, false);
      }
   }
}

package com.example.beautifuldecor.block;

import com.example.beautifuldecor.entity.SeatEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class ModBlock extends Block {
   public static final DirectionProperty FACING = BlockStateProperties.f_61374_;
   private final VoxelShape shape;
   private final boolean canSit;
   private final double sitYOffset;
   private static final VoxelShape DEFAULT_SHAPE = Shapes.m_83048_(0.03125, 0.0, 0.03125, 0.96875, 1.0, 0.96875);

   public ModBlock(Properties properties) {
      this(properties, DEFAULT_SHAPE, false, 0.4);
   }

   public ModBlock(Properties properties, VoxelShape shape) {
      this(properties, shape, false, 0.4);
   }

   public ModBlock(Properties properties, VoxelShape shape, boolean canSit) {
      this(properties, shape, canSit, 0.4);
   }

   public ModBlock(Properties properties, VoxelShape shape, boolean canSit, double sitYOffset) {
      super(properties);
      this.shape = shape;
      this.canSit = canSit;
      this.sitYOffset = sitYOffset;
      this.m_49959_((BlockState)((BlockState)this.f_49792_.m_61090_()).m_61124_(FACING, Direction.NORTH));
   }

   protected void m_7926_(Builder<Block, BlockState> builder) {
      builder.m_61104_(new Property[]{FACING});
   }

   public BlockState m_5573_(BlockPlaceContext context) {
      return (BlockState)this.m_49966_().m_61124_(FACING, context.m_8125_().m_122424_());
   }

   public BlockState m_6843_(BlockState state, Rotation rotation) {
      return (BlockState)state.m_61124_(FACING, rotation.m_55954_((Direction)state.m_61143_(FACING)));
   }

   public BlockState m_6943_(BlockState state, Mirror mirror) {
      return state.m_60717_(mirror.m_54846_((Direction)state.m_61143_(FACING)));
   }

   public VoxelShape m_5940_(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return this.shape;
   }

   public VoxelShape m_5939_(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return this.shape;
   }

   public InteractionResult m_6227_(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      if (this.canSit && !player.m_6144_()) {
         if (!level.f_46443_) {
            SeatEntity seat = new SeatEntity(level, pos, this.sitYOffset);
            level.m_7967_(seat);
            player.m_20329_(seat);
         }

         return InteractionResult.m_19078_(level.f_46443_);
      } else {
         if (!level.f_46443_) {
            level.m_5594_(null, pos, SoundEvents.f_12635_, SoundSource.BLOCKS, 0.6F, 1.2F);
         }

         return InteractionResult.m_19078_(level.f_46443_);
      }
   }

   public static VoxelShape m_49796_(double x1, double y1, double z1, double x2, double y2, double z2) {
      return Shapes.m_83048_(x1 / 16.0, y1 / 16.0, z1 / 16.0, x2 / 16.0, y2 / 16.0, z2 / 16.0);
   }
}

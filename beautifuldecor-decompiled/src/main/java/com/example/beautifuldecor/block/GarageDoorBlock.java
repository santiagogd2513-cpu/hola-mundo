package com.example.beautifuldecor.block;

import com.example.beautifuldecor.block.entity.GarageDoorBlockEntity;
import com.example.beautifuldecor.init.ModSounds;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.Direction.Plane;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class GarageDoorBlock extends Block implements EntityBlock {
   public static final DirectionProperty FACING = BlockStateProperties.f_61374_;
   public static final IntegerProperty PART = IntegerProperty.m_61631_("part", 0, 8);
   public static final IntegerProperty RAISE = IntegerProperty.m_61631_("raise", 0, 12);
   public static final BooleanProperty OPEN = BlockStateProperties.f_61446_;
   public static final BooleanProperty POWERED = BlockStateProperties.f_61448_;
   public static final int MAX_RAISE = 12;
   private static final int STEP_TICKS = 2;
   private static final VoxelShape[][][] SHAPES = buildAllShapes();

   public GarageDoorBlock(Properties properties) {
      super(properties);
      this.m_49959_(
         (BlockState)((BlockState)((BlockState)((BlockState)((BlockState)((BlockState)this.f_49792_.m_61090_()).m_61124_(FACING, Direction.NORTH))
                     .m_61124_(PART, 0))
                  .m_61124_(RAISE, 0))
               .m_61124_(OPEN, Boolean.FALSE))
            .m_61124_(POWERED, Boolean.FALSE)
      );
   }

   protected void m_7926_(Builder<Block, BlockState> builder) {
      builder.m_61104_(new Property[]{FACING, PART, RAISE, OPEN, POWERED});
   }

   private static VoxelShape px(double x1, double y1, double z1, double x2, double y2, double z2) {
      return Shapes.m_83048_(x1 / 16.0, y1 / 16.0, z1 / 16.0, x2 / 16.0, y2 / 16.0, z2 / 16.0);
   }

   private static VoxelShape northShape(int part, int raise) {
      int col = part % 3;
      int row = part / 3;
      VoxelShape shape = Shapes.m_83040_();
      double railTop = row == 2 ? 13.0 : 16.0;
      if (col == 0) {
         shape = Shapes.m_83110_(shape, px(14.0, 0.0, 4.0, 16.0, railTop, 12.0));
      } else if (col == 2) {
         shape = Shapes.m_83110_(shape, px(0.0, 0.0, 4.0, 2.0, railTop, 12.0));
      }

      if (row == 2) {
         shape = Shapes.m_83110_(shape, px(0.0, 13.0, 3.0, 16.0, 16.0, 13.0));
      }

      if (16 * row + 16 > 4 * raise) {
         double yLow = Math.max(0, 4 * raise - 16 * row);
         double xFrom = col == 2 ? 2.0 : 0.0;
         double xTo = col == 0 ? 14.0 : 16.0;
         shape = Shapes.m_83110_(shape, px(xFrom, yLow, 7.0, xTo, 16.0, 9.0));
      }

      return shape;
   }

   private static VoxelShape[][][] buildAllShapes() {
      VoxelShape[][][] all = new VoxelShape[4][9][13];

      for (int part = 0; part < 9; part++) {
         for (int raise = 0; raise <= 12; raise++) {
            VoxelShape north = northShape(part, raise);

            for (Direction facing : Plane.HORIZONTAL) {
               all[facing.m_122416_()][part][raise] = ShapeRotator.rotate(north, facing);
            }
         }
      }

      return all;
   }

   private static VoxelShape shapeFor(BlockState state) {
      return SHAPES[((Direction)state.m_61143_(FACING)).m_122416_()][state.m_61143_(PART)][state.m_61143_(RAISE)];
   }

   public VoxelShape m_5940_(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return shapeFor(state);
   }

   public VoxelShape m_5939_(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return shapeFor(state);
   }

   public PushReaction getPistonPushReaction(BlockState state) {
      return PushReaction.BLOCK;
   }

   public static BlockPos partPos(BlockPos origin, Direction facing, int part) {
      return origin.m_5484_(facing.m_122428_(), part % 3).m_6630_(part / 3);
   }

   public static BlockPos originOf(BlockPos pos, BlockState state) {
      int part = (Integer)state.m_61143_(PART);
      return pos.m_5484_(((Direction)state.m_61143_(FACING)).m_122427_(), part % 3).m_6625_(part / 3);
   }

   @Nullable
   public BlockEntity m_142194_(BlockPos pos, BlockState state) {
      return state.m_61143_(PART) == 0 ? new GarageDoorBlockEntity(pos, state) : null;
   }

   public static int[] colorsAt(BlockGetter level, BlockPos pos, BlockState state) {
      return state.m_60734_() instanceof GarageDoorBlock && level.m_7702_(originOf(pos, state)) instanceof GarageDoorBlockEntity door
         ? door.getColors()
         : GarageColors.defaults();
   }

   public static void applyColors(Level level, BlockPos pos, int[] colors) {
      BlockState state = level.m_8055_(pos);
      if (state.m_60734_() instanceof GarageDoorBlock && level.m_7702_(originOf(pos, state)) instanceof GarageDoorBlockEntity door) {
         door.setColors(colors);
      }
   }

   @Nullable
   public BlockState m_5573_(BlockPlaceContext context) {
      Direction facing = context.m_8125_().m_122424_();
      BlockPos origin = context.m_8083_();
      Level level = context.m_43725_();

      for (int part = 0; part < 9; part++) {
         BlockPos p = partPos(origin, facing, part);
         if (level.m_151570_(p) || !level.m_8055_(p).m_60629_(context)) {
            return null;
         }
      }

      return (BlockState)((BlockState)this.m_49966_().m_61124_(FACING, facing)).m_61124_(PART, 0);
   }

   public void m_6402_(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
      if (!level.f_46443_) {
         Direction facing = (Direction)state.m_61143_(FACING);

         for (int part = 1; part < 9; part++) {
            level.m_7731_(partPos(pos, facing, part), (BlockState)state.m_61124_(PART, part), 3);
         }

         this.updatePower(level, pos, facing);
      }
   }

   public void m_5707_(Level level, BlockPos pos, BlockState state, Player player) {
      if (!level.f_46443_ && !player.m_7500_() && (Integer)state.m_61143_(PART) != 0) {
         BlockPos origin = originOf(pos, state);
         BlockState originState = level.m_8055_(origin);
         if (originState.m_60713_(this)) {
            Block.m_49881_(originState, level, origin, null, player, player.m_21205_());
         }
      }

      super.m_5707_(level, pos, state, player);
   }

   public void m_6810_(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
      if (!state.m_60713_(newState.m_60734_())) {
         Direction facing = (Direction)state.m_61143_(FACING);
         BlockPos origin = originOf(pos, state);

         for (int part = 0; part < 9; part++) {
            BlockPos p = partPos(origin, facing, part);
            if (!p.equals(pos)) {
               BlockState s = level.m_8055_(p);
               if (s.m_60713_(this) && s.m_61143_(FACING) == facing && (Integer)s.m_61143_(PART) == part) {
                  level.m_7471_(p, false);
               }
            }
         }
      }

      super.m_6810_(state, level, pos, newState, isMoving);
   }

   public InteractionResult m_6227_(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      if (!level.f_46443_) {
         this.setOpen(level, originOf(pos, state), (Direction)state.m_61143_(FACING), !(Boolean)state.m_61143_(OPEN));
      }

      return InteractionResult.m_19078_(level.f_46443_);
   }

   private void setOpen(Level level, BlockPos origin, Direction facing, boolean open) {
      boolean changed = false;

      for (int part = 0; part < 9; part++) {
         BlockPos p = partPos(origin, facing, part);
         BlockState s = level.m_8055_(p);
         if (s.m_60713_(this) && (Boolean)s.m_61143_(OPEN) != open) {
            level.m_7731_(p, (BlockState)s.m_61124_(OPEN, open), 2);
            changed = true;
         }
      }

      if (changed) {
         BlockPos center = partPos(origin, facing, 4);
         level.m_5594_(null, center, (SoundEvent)ModSounds.GARAGE_DOOR.get(), SoundSource.BLOCKS, 0.9F, open ? 1.0F : 0.92F);
         level.m_186460_(origin, this, 2);
      }
   }

   public void m_6861_(BlockState state, Level level, BlockPos pos, Block block, BlockPos fromPos, boolean isMoving) {
      if (!level.f_46443_) {
         this.updatePower(level, originOf(pos, state), (Direction)state.m_61143_(FACING));
      }
   }

   private void updatePower(Level level, BlockPos origin, Direction facing) {
      BlockState originState = level.m_8055_(origin);
      if (originState.m_60713_(this)) {
         boolean powered = false;

         for (int part = 0; part < 9 && !powered; part++) {
            powered = level.m_276867_(partPos(origin, facing, part));
         }

         if (powered != (Boolean)originState.m_61143_(POWERED)) {
            for (int part = 0; part < 9; part++) {
               BlockPos p = partPos(origin, facing, part);
               BlockState s = level.m_8055_(p);
               if (s.m_60713_(this)) {
                  level.m_7731_(p, (BlockState)s.m_61124_(POWERED, powered), 2);
               }
            }

            if (powered != (Boolean)originState.m_61143_(OPEN)) {
               this.setOpen(level, origin, facing, powered);
            }
         }
      }
   }

   public void m_213897_(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
      if ((Integer)state.m_61143_(PART) == 0) {
         Direction facing = (Direction)state.m_61143_(FACING);
         boolean open = (Boolean)state.m_61143_(OPEN);
         int raise = (Integer)state.m_61143_(RAISE);
         int next = open ? Math.min(12, raise + 1) : Math.max(0, raise - 1);
         if (next != raise) {
            if (!open && personUnder(level, pos, facing, next, raise)) {
               level.m_186460_(pos, this, 4);
            } else {
               for (int part = 0; part < 9; part++) {
                  BlockPos p = partPos(pos, facing, part);
                  BlockState s = level.m_8055_(p);
                  if (s.m_60713_(this)) {
                     level.m_7731_(p, (BlockState)s.m_61124_(RAISE, next), 2);
                  }
               }

               if (next != (open ? 12 : 0)) {
                  level.m_186460_(pos, this, 2);
               } else if (!open) {
                  level.m_5594_(null, partPos(pos, facing, 4), SoundEvents.f_12055_, SoundSource.BLOCKS, 0.7F, 0.7F);
               }
            }
         }
      }
   }

   private static boolean personUnder(Level level, BlockPos origin, Direction facing, int nextRaise, int raise) {
      BlockPos last = partPos(origin, facing, 2);
      double minX = Math.min(origin.m_123341_(), last.m_123341_());
      double maxX = Math.max(origin.m_123341_(), last.m_123341_()) + 1.0;
      double minZ = Math.min(origin.m_123343_(), last.m_123343_());
      double maxZ = Math.max(origin.m_123343_(), last.m_123343_()) + 1.0;
      double y0 = origin.m_123342_() + 0.25 * nextRaise;
      double y1 = origin.m_123342_() + 0.25 * raise;
      if (facing.m_122434_() == Axis.Z) {
         minZ = origin.m_123343_() + 0.4375;
         maxZ = origin.m_123343_() + 0.5625;
      } else {
         minX = origin.m_123341_() + 0.4375;
         maxX = origin.m_123341_() + 0.5625;
      }

      AABB band = new AABB(minX, y0, minZ, maxX, y1, maxZ);
      List<Entity> inside = level.m_6443_(Entity.class, band, e -> !e.m_5833_() && (e instanceof LivingEntity || e.m_5829_()));
      return !inside.isEmpty();
   }
}

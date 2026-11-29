package com.example.beautifuldecor.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class ConveyorBeltBlock extends Block {
   public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
   public static final EnumProperty<ConveyorBeltBlock.Shape> SHAPE = EnumProperty.create("shape", ConveyorBeltBlock.Shape.class);
   public static final double TOP = 0.25;
   private static final VoxelShape BASE = Block.box(0.0, 0.0, 0.0, 16.0, 4.0, 16.0);
   private static final double ITEM_SPEED = 0.11;
   private static final double LIVING_PUSH = 0.05;

   public ConveyorBeltBlock(Properties properties) {
      super(properties);
      this.registerDefaultState(
         (BlockState)((BlockState)((BlockState)this.stateDefinition.any()).setValue(FACING, Direction.NORTH)).setValue(SHAPE, ConveyorBeltBlock.Shape.STRAIGHT)
      );
   }

   protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
      builder.add(new Property[]{FACING, SHAPE});
   }

   private static boolean feeds(BlockGetter level, BlockPos from, Direction towards) {
      BlockState s = level.getBlockState(from);
      return s.getBlock() instanceof ConveyorBeltBlock && s.getValue(FACING) == towards;
   }

   public static ConveyorBeltBlock.Shape shapeFor(BlockGetter level, BlockPos pos, Direction facing) {
      if (feeds(level, pos.relative(facing.getOpposite()), facing)) {
         return ConveyorBeltBlock.Shape.STRAIGHT;
      } else {
         boolean left = feeds(level, pos.relative(facing.getCounterClockWise()), facing.getClockWise());
         boolean right = feeds(level, pos.relative(facing.getClockWise()), facing.getCounterClockWise());
         if (left && !right) {
            return ConveyorBeltBlock.Shape.CURVE_LEFT;
         } else {
            return right && !left ? ConveyorBeltBlock.Shape.CURVE_RIGHT : ConveyorBeltBlock.Shape.STRAIGHT;
         }
      }
   }

   public BlockState getStateForPlacement(BlockPlaceContext context) {
      Direction facing = context.getHorizontalDirection();
      return (BlockState)((BlockState)this.defaultBlockState().setValue(FACING, facing)).setValue(SHAPE, shapeFor(context.getLevel(), context.getClickedPos(), facing));
   }

   public BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
      return direction.getAxis().isHorizontal() ? (BlockState)state.setValue(SHAPE, shapeFor(level, pos, (Direction)state.getValue(FACING))) : state;
   }

   public BlockState rotate(BlockState state, Rotation rotation) {
      return (BlockState)state.setValue(FACING, rotation.rotate((Direction)state.getValue(FACING)));
   }

   public BlockState mirror(BlockState state, Mirror mirror) {
      return state.rotate(mirror.getRotation((Direction)state.getValue(FACING)));
   }

   public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return BASE;
   }

   public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return BASE;
   }

   static Direction directionAt(BlockState state, BlockPos pos, double x, double z) {
      Direction facing = (Direction)state.getValue(FACING);
      ConveyorBeltBlock.Shape shape = (ConveyorBeltBlock.Shape)state.getValue(SHAPE);
      if (shape == ConveyorBeltBlock.Shape.STRAIGHT) {
         return facing;
      } else {
         Direction entry = shape == ConveyorBeltBlock.Shape.CURVE_LEFT ? facing.getClockWise() : facing.getCounterClockWise();
         double along = (x - (pos.getX() + 0.5)) * entry.getStepX() + (z - (pos.getZ() + 0.5)) * entry.getStepZ();
         return along < 0.0 ? entry : facing;
      }
   }

   public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
      boolean player = entity instanceof Player;
      if (level.isClientSide == player) {
         boolean living = entity instanceof LivingEntity;
         if (living || entity instanceof ItemEntity || entity instanceof ExperienceOrb) {
            if (entity.onGround() && !entity.isShiftKeyDown() && pos.equals(entity.blockPosition())) {
               double above = entity.getY() - pos.getY();
               if (!(above < 0.2) && !(above > 0.75)) {
                  Direction dir = directionAt(state, pos, entity.getX(), entity.getZ());
                  Direction side = dir.getClockWise();
                  Vec3 motion = entity.getDeltaMovement();
                  if (living) {
                     entity.setDeltaMovement(motion.x + dir.getStepX() * 0.05, motion.y, motion.z + dir.getStepZ() * 0.05);
                  } else {
                     double lateral = (entity.getX() - (pos.getX() + 0.5)) * side.getStepX()
                        + (entity.getZ() - (pos.getZ() + 0.5)) * side.getStepZ();
                     double pull = Mth.clamp(-lateral * 0.3, -0.04, 0.04);
                     entity.setDeltaMovement(dir.getStepX() * 0.11 + side.getStepX() * pull, motion.y, dir.getStepZ() * 0.11 + side.getStepZ() * pull);
                  }
               }
            }
         }
      }
   }

   public boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
      return true;
   }

   public static enum Shape implements StringRepresentable {
      STRAIGHT("straight"),
      CURVE_LEFT("curve_left"),
      CURVE_RIGHT("curve_right");

      private final String name;

      private Shape(String name) {
         this.name = name;
      }

      public String getSerializedName() {
         return this.name;
      }
   }
}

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
   public static final DirectionProperty FACING = BlockStateProperties.f_61374_;
   public static final EnumProperty<ConveyorBeltBlock.Shape> SHAPE = EnumProperty.m_61587_("shape", ConveyorBeltBlock.Shape.class);
   public static final double TOP = 0.25;
   private static final VoxelShape BASE = Block.m_49796_(0.0, 0.0, 0.0, 16.0, 4.0, 16.0);
   private static final double ITEM_SPEED = 0.11;
   private static final double LIVING_PUSH = 0.05;

   public ConveyorBeltBlock(Properties properties) {
      super(properties);
      this.m_49959_(
         (BlockState)((BlockState)((BlockState)this.f_49792_.m_61090_()).m_61124_(FACING, Direction.NORTH)).m_61124_(SHAPE, ConveyorBeltBlock.Shape.STRAIGHT)
      );
   }

   protected void m_7926_(Builder<Block, BlockState> builder) {
      builder.m_61104_(new Property[]{FACING, SHAPE});
   }

   private static boolean feeds(BlockGetter level, BlockPos from, Direction towards) {
      BlockState s = level.m_8055_(from);
      return s.m_60734_() instanceof ConveyorBeltBlock && s.m_61143_(FACING) == towards;
   }

   public static ConveyorBeltBlock.Shape shapeFor(BlockGetter level, BlockPos pos, Direction facing) {
      if (feeds(level, pos.m_121945_(facing.m_122424_()), facing)) {
         return ConveyorBeltBlock.Shape.STRAIGHT;
      } else {
         boolean left = feeds(level, pos.m_121945_(facing.m_122428_()), facing.m_122427_());
         boolean right = feeds(level, pos.m_121945_(facing.m_122427_()), facing.m_122428_());
         if (left && !right) {
            return ConveyorBeltBlock.Shape.CURVE_LEFT;
         } else {
            return right && !left ? ConveyorBeltBlock.Shape.CURVE_RIGHT : ConveyorBeltBlock.Shape.STRAIGHT;
         }
      }
   }

   public BlockState m_5573_(BlockPlaceContext context) {
      Direction facing = context.m_8125_();
      return (BlockState)((BlockState)this.m_49966_().m_61124_(FACING, facing)).m_61124_(SHAPE, shapeFor(context.m_43725_(), context.m_8083_(), facing));
   }

   public BlockState m_7417_(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
      return direction.m_122434_().m_122479_() ? (BlockState)state.m_61124_(SHAPE, shapeFor(level, pos, (Direction)state.m_61143_(FACING))) : state;
   }

   public BlockState m_6843_(BlockState state, Rotation rotation) {
      return (BlockState)state.m_61124_(FACING, rotation.m_55954_((Direction)state.m_61143_(FACING)));
   }

   public BlockState m_6943_(BlockState state, Mirror mirror) {
      return state.m_60717_(mirror.m_54846_((Direction)state.m_61143_(FACING)));
   }

   public VoxelShape m_5940_(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return BASE;
   }

   public VoxelShape m_5939_(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return BASE;
   }

   static Direction directionAt(BlockState state, BlockPos pos, double x, double z) {
      Direction facing = (Direction)state.m_61143_(FACING);
      ConveyorBeltBlock.Shape shape = (ConveyorBeltBlock.Shape)state.m_61143_(SHAPE);
      if (shape == ConveyorBeltBlock.Shape.STRAIGHT) {
         return facing;
      } else {
         Direction entry = shape == ConveyorBeltBlock.Shape.CURVE_LEFT ? facing.m_122427_() : facing.m_122428_();
         double along = (x - (pos.m_123341_() + 0.5)) * entry.m_122429_() + (z - (pos.m_123343_() + 0.5)) * entry.m_122431_();
         return along < 0.0 ? entry : facing;
      }
   }

   public void m_7892_(BlockState state, Level level, BlockPos pos, Entity entity) {
      boolean player = entity instanceof Player;
      if (level.f_46443_ == player) {
         boolean living = entity instanceof LivingEntity;
         if (living || entity instanceof ItemEntity || entity instanceof ExperienceOrb) {
            if (entity.m_20096_() && !entity.m_6144_() && pos.equals(entity.m_20183_())) {
               double above = entity.m_20186_() - pos.m_123342_();
               if (!(above < 0.2) && !(above > 0.75)) {
                  Direction dir = directionAt(state, pos, entity.m_20185_(), entity.m_20189_());
                  Direction side = dir.m_122427_();
                  Vec3 motion = entity.m_20184_();
                  if (living) {
                     entity.m_20334_(motion.f_82479_ + dir.m_122429_() * 0.05, motion.f_82480_, motion.f_82481_ + dir.m_122431_() * 0.05);
                  } else {
                     double lateral = (entity.m_20185_() - (pos.m_123341_() + 0.5)) * side.m_122429_()
                        + (entity.m_20189_() - (pos.m_123343_() + 0.5)) * side.m_122431_();
                     double pull = Mth.m_14008_(-lateral * 0.3, -0.04, 0.04);
                     entity.m_20334_(dir.m_122429_() * 0.11 + side.m_122429_() * pull, motion.f_82480_, dir.m_122431_() * 0.11 + side.m_122431_() * pull);
                  }
               }
            }
         }
      }
   }

   public boolean m_7420_(BlockState state, BlockGetter level, BlockPos pos) {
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

      public String m_7912_() {
         return this.name;
      }
   }
}

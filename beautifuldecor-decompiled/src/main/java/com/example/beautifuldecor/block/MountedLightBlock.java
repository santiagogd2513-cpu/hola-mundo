package com.example.beautifuldecor.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Plane;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class MountedLightBlock extends ToggleBlock {
   public static final EnumProperty<AttachFace> FACE = BlockStateProperties.f_61376_;
   private final VoxelShape[][] shapes = new VoxelShape[3][4];
   private final boolean defaultOn;

   public MountedLightBlock(Properties properties, AABB ceilingBox, boolean defaultOn) {
      super(properties, Shapes.m_83064_(ceilingBox), true);
      this.defaultOn = defaultOn;

      for (AttachFace face : AttachFace.values()) {
         for (Direction facing : Plane.HORIZONTAL) {
            this.shapes[face.ordinal()][facing.m_122416_()] = Shapes.m_83064_(transform(ceilingBox, face, facing));
         }
      }

      this.m_49959_((BlockState)((BlockState)this.m_49966_().m_61124_(FACE, AttachFace.CEILING)).m_61124_(OPEN, defaultOn));
   }

   private static AABB transform(AABB b, AttachFace face, Direction facing) {
      double[] lo = new double[]{b.f_82288_, b.f_82289_, b.f_82290_};
      double[] hi = new double[]{b.f_82291_, b.f_82292_, b.f_82293_};
      double[] a = point(lo, face, facing);
      double[] c = point(hi, face, facing);
      return new AABB(Math.min(a[0], c[0]), Math.min(a[1], c[1]), Math.min(a[2], c[2]), Math.max(a[0], c[0]), Math.max(a[1], c[1]), Math.max(a[2], c[2]));
   }

   private static double[] point(double[] p, AttachFace face, Direction facing) {
      double x = p[0];
      double y = p[1];
      double z = p[2];
      int turns;
      if (face == AttachFace.FLOOR) {
         y = 1.0 - y;
         z = 1.0 - z;
         turns = facing.m_122416_();
      } else if (face == AttachFace.WALL) {
         double nz = 1.0 - y;
         y = z;
         z = nz;
         turns = facing.m_122416_();
      } else {
         turns = facing.m_122416_();
      }

      for (int i = 0; i < turns; i++) {
         double nx = 1.0 - z;
         double nz = x;
         x = nx;
         z = nz;
      }

      return new double[]{x, y, z};
   }

   @Override
   protected void m_7926_(Builder<Block, BlockState> builder) {
      super.m_7926_(builder);
      builder.m_61104_(new Property[]{FACE});
   }

   @Override
   public BlockState m_5573_(BlockPlaceContext context) {
      Direction clicked = context.m_43719_();
      AttachFace face;
      Direction facing;
      if (clicked == Direction.DOWN) {
         face = AttachFace.CEILING;
         facing = context.m_8125_();
      } else if (clicked == Direction.UP) {
         face = AttachFace.FLOOR;
         facing = context.m_8125_();
      } else {
         face = AttachFace.WALL;
         facing = clicked;
      }

      return (BlockState)((BlockState)((BlockState)this.m_49966_().m_61124_(FACE, face)).m_61124_(FACING, facing)).m_61124_(OPEN, this.defaultOn);
   }

   private VoxelShape shapeOf(BlockState state) {
      return this.shapes[((AttachFace)state.m_61143_(FACE)).ordinal()][((Direction)state.m_61143_(FACING)).m_122416_()];
   }

   @Override
   public VoxelShape m_5940_(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return this.shapeOf(state);
   }

   @Override
   public VoxelShape m_5939_(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return Shapes.m_83040_();
   }
}

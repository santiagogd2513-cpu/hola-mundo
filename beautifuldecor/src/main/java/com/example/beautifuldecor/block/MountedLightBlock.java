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
   public static final EnumProperty<AttachFace> FACE = BlockStateProperties.ATTACH_FACE;
   private final VoxelShape[][] shapes = new VoxelShape[3][4];
   private final boolean defaultOn;

   public MountedLightBlock(Properties properties, AABB ceilingBox, boolean defaultOn) {
      super(properties, Shapes.create(ceilingBox), true);
      this.defaultOn = defaultOn;

      for (AttachFace face : AttachFace.values()) {
         for (Direction facing : Plane.HORIZONTAL) {
            this.shapes[face.ordinal()][facing.get2DDataValue()] = Shapes.create(transform(ceilingBox, face, facing));
         }
      }

      this.registerDefaultState((BlockState)((BlockState)this.defaultBlockState().setValue(FACE, AttachFace.CEILING)).setValue(OPEN, defaultOn));
   }

   private static AABB transform(AABB b, AttachFace face, Direction facing) {
      double[] lo = new double[]{b.minX, b.minY, b.minZ};
      double[] hi = new double[]{b.maxX, b.maxY, b.maxZ};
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
         turns = facing.get2DDataValue();
      } else if (face == AttachFace.WALL) {
         double nz = 1.0 - y;
         y = z;
         z = nz;
         turns = facing.get2DDataValue();
      } else {
         turns = facing.get2DDataValue();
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
   protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
      super.createBlockStateDefinition(builder);
      builder.add(new Property[]{FACE});
   }

   @Override
   public BlockState getStateForPlacement(BlockPlaceContext context) {
      Direction clicked = context.getClickedFace();
      AttachFace face;
      Direction facing;
      if (clicked == Direction.DOWN) {
         face = AttachFace.CEILING;
         facing = context.getHorizontalDirection();
      } else if (clicked == Direction.UP) {
         face = AttachFace.FLOOR;
         facing = context.getHorizontalDirection();
      } else {
         face = AttachFace.WALL;
         facing = clicked;
      }

      return (BlockState)((BlockState)((BlockState)this.defaultBlockState().setValue(FACE, face)).setValue(FACING, facing)).setValue(OPEN, this.defaultOn);
   }

   private VoxelShape shapeOf(BlockState state) {
      return this.shapes[((AttachFace)state.getValue(FACE)).ordinal()][((Direction)state.getValue(FACING)).get2DDataValue()];
   }

   @Override
   public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return this.shapeOf(state);
   }

   @Override
   public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return Shapes.empty();
   }
}

package com.example.beautifuldecor.block;

import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Plane;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class ShapeRotator {
   private ShapeRotator() {
   }

   public static VoxelShape rotate(VoxelShape northShape, Direction facing) {
      int steps = switch (facing) {
         case EAST -> 1;
         case SOUTH -> 2;
         case WEST -> 3;
         default -> 0;
      };
      VoxelShape current = northShape;

      for (int i = 0; i < steps; i++) {
         VoxelShape[] next = new VoxelShape[]{Shapes.m_83040_()};
         current.m_83286_((x1, y1, z1, x2, y2, z2) -> next[0] = Shapes.m_83110_(next[0], Shapes.m_83048_(1.0 - z2, y1, x1, 1.0 - z1, y2, x2)));
         current = next[0];
      }

      return current;
   }

   public static VoxelShape[] all(VoxelShape northShape) {
      VoxelShape[] shapes = new VoxelShape[4];

      for (Direction d : Plane.HORIZONTAL) {
         shapes[d.m_122416_()] = rotate(northShape, d);
      }

      return shapes;
   }
}

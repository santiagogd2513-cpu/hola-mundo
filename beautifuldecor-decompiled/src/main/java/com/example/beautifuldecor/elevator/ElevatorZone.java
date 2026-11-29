package com.example.beautifuldecor.elevator;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;

public record ElevatorZone(int minX, int minY, int minZ, int sizeX, int sizeY, int sizeZ) {
   public static ElevatorZone of(BlockPos controller, Direction facing, int width, int depth, int height) {
      return of(controller, facing, width, depth, height, 0, 0, 0);
   }

   public static ElevatorZone of(BlockPos controller, Direction facing, int width, int depth, int height, int offX, int offY, int offZ) {
      Direction right = facing.m_122427_();
      int left = (width - 1) / 2;
      int rightCount = width - 1 - left;
      int ax = controller.m_123341_() + facing.m_122429_() + right.m_122429_() * -left;
      int az = controller.m_123343_() + facing.m_122431_() + right.m_122431_() * -left;
      int bx = controller.m_123341_() + facing.m_122429_() * depth + right.m_122429_() * rightCount;
      int bz = controller.m_123343_() + facing.m_122431_() * depth + right.m_122431_() * rightCount;
      int minX = Math.min(ax, bx);
      int minZ = Math.min(az, bz);
      int sizeX = Math.abs(ax - bx) + 1;
      int sizeZ = Math.abs(az - bz) + 1;
      return new ElevatorZone(minX + offX, controller.m_123342_() - 1 + offY, minZ + offZ, sizeX, height, sizeZ);
   }

   public int maxX() {
      return this.minX + this.sizeX - 1;
   }

   public int maxY() {
      return this.minY + this.sizeY - 1;
   }

   public int maxZ() {
      return this.minZ + this.sizeZ - 1;
   }

   public int cells() {
      return this.sizeX * this.sizeY * this.sizeZ;
   }

   public ElevatorZone atY(int newMinY) {
      return new ElevatorZone(this.minX, newMinY, this.minZ, this.sizeX, this.sizeY, this.sizeZ);
   }

   public ElevatorZone shifted(int dx, int dy, int dz) {
      return new ElevatorZone(this.minX + dx, this.minY + dy, this.minZ + dz, this.sizeX, this.sizeY, this.sizeZ);
   }

   public int minAlong(int axis) {
      return axis == 0 ? this.minX : (axis == 2 ? this.minZ : this.minY);
   }

   public boolean contains(int x, int y, int z) {
      return x >= this.minX && x <= this.maxX() && y >= this.minY && y <= this.maxY() && z >= this.minZ && z <= this.maxZ();
   }

   public AABB toAabb() {
      return new AABB(this.minX, this.minY, this.minZ, this.minX + this.sizeX, this.minY + this.sizeY, this.minZ + this.sizeZ);
   }
}

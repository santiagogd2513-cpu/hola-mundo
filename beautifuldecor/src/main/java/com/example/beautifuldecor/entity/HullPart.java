package com.example.beautifuldecor.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.entity.PartEntity;

public class HullPart extends PartEntity<Entity> {
   public HullPart(Entity parent) {
      super(parent);
   }

   public void place(AABB box) {
      this.setBoundingBox(box);
      this.setPosRaw((box.minX + box.maxX) * 0.5, box.minY, (box.minZ + box.maxZ) * 0.5);
   }

   protected void defineSynchedData() {
   }

   protected void readAdditionalSaveData(CompoundTag tag) {
   }

   protected void addAdditionalSaveData(CompoundTag tag) {
   }

   public boolean canBeCollidedWith() {
      return true;
   }

   public boolean isPickable() {
      return false;
   }

   public boolean isPushable() {
      return false;
   }

   public boolean hurt(DamageSource source, float amount) {
      return false;
   }
}

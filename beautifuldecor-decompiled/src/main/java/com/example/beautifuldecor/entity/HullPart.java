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
      this.m_20011_(box);
      this.m_20343_((box.f_82288_ + box.f_82291_) * 0.5, box.f_82289_, (box.f_82290_ + box.f_82293_) * 0.5);
   }

   protected void m_8097_() {
   }

   protected void m_7378_(CompoundTag tag) {
   }

   protected void m_7380_(CompoundTag tag) {
   }

   public boolean m_5829_() {
      return true;
   }

   public boolean m_6087_() {
      return false;
   }

   public boolean m_6094_() {
      return false;
   }

   public boolean m_6469_(DamageSource source, float amount) {
      return false;
   }
}

package com.example.beautifuldecor.block.entity;

import com.example.beautifuldecor.entity.RailPath;
import com.example.beautifuldecor.entity.WideArc;
import com.example.beautifuldecor.init.ModBlockEntities;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class WideRailBlockEntity extends BlockEntity {
   private BlockPos corner = BlockPos.f_121853_;
   private int side1;
   private int side2;
   private int level;
   @Nullable
   private WideArc.Piece piece;
   private boolean pieceDone;

   public WideRailBlockEntity(BlockPos pos, BlockState state) {
      super((BlockEntityType)ModBlockEntities.WIDE_RAIL.get(), pos, state);
   }

   public void set(BlockPos corner, RailPath.Side s1, RailPath.Side s2, int level) {
      this.corner = corner;
      this.side1 = s1.ordinal();
      this.side2 = s2.ordinal();
      this.level = level;
      this.pieceDone = false;
      this.piece = null;
      this.m_6596_();
   }

   public BlockPos corner() {
      return this.corner;
   }

   public RailPath.Side side1() {
      return RailPath.Side.values()[this.side1];
   }

   public RailPath.Side side2() {
      return RailPath.Side.values()[this.side2];
   }

   public int arcLevel() {
      return this.level;
   }

   @Nullable
   public WideArc.Piece piece() {
      if (!this.pieceDone) {
         this.pieceDone = true;
         this.piece = null;
         if (this.level >= 1) {
            BlockPos p = this.m_58899_();

            for (WideArc.Cell c : WideArc.cells(this.corner.m_123341_(), this.corner.m_123343_(), this.side1(), this.side2(), this.level)) {
               if (c.x == p.m_123341_() && c.z == p.m_123343_()) {
                  this.piece = c.piece;
                  break;
               }
            }
         }
      }

      return this.piece;
   }

   protected void m_183515_(CompoundTag tag) {
      super.m_183515_(tag);
      tag.m_128356_("Corner", this.corner.m_121878_());
      tag.m_128405_("S1", this.side1);
      tag.m_128405_("S2", this.side2);
      tag.m_128405_("K", this.level);
   }

   public void m_142466_(CompoundTag tag) {
      super.m_142466_(tag);
      this.corner = BlockPos.m_122022_(tag.m_128454_("Corner"));
      this.side1 = Math.floorMod(tag.m_128451_("S1"), 4);
      this.side2 = Math.floorMod(tag.m_128451_("S2"), 4);
      this.level = tag.m_128451_("K");
      this.pieceDone = false;
      this.piece = null;
   }

   public CompoundTag m_5995_() {
      CompoundTag tag = new CompoundTag();
      this.m_183515_(tag);
      return tag;
   }

   public Packet<ClientGamePacketListener> m_58483_() {
      return ClientboundBlockEntityDataPacket.m_195640_(this);
   }
}

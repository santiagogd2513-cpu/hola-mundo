package com.example.beautifuldecor.block;

import com.example.beautifuldecor.block.entity.WideRailBlockEntity;
import com.example.beautifuldecor.entity.RailPath;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RailBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.RailShape;

public class FreightRailBlock extends RailBlock {
   public FreightRailBlock(Properties properties) {
      super(properties);
   }

   public int family() {
      return 0;
   }

   public static RailPath.Piece pieceAt(BlockGetter level, BlockPos pos, BlockState state, int family) {
      Block block = state.getBlock();
      if (block instanceof FreightRailBlock rail) {
         return rail.family() == family ? pathShape(state) : null;
      } else {
         return block instanceof WideRailBlock wide && wide.family() == family && level.getBlockEntity(pos) instanceof WideRailBlockEntity be ? be.piece() : null;
      }
   }

   public static RailPath.Shape pathShape(BlockState state) {
      RailShape shape = (RailShape)state.getValue(BlockStateProperties.RAIL_SHAPE);
      return RailPath.Shape.valueOf(shape.name());
   }
}

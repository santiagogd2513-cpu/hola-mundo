package com.example.beautifuldecor.block;

import com.example.beautifuldecor.block.entity.RadioSpeakerBlockEntity;
import com.example.beautifuldecor.item.RadioSpeakerItem;
import com.example.beautifuldecor.radio.RadioEntry;
import com.example.beautifuldecor.radio.RadioHub;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class RadioSpeakerBlock extends BaseEntityBlock {
   public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
   public static final BooleanProperty WALL = BooleanProperty.create("wall");
   private static final VoxelShape[] WALL_SHAPES = ShapeRotator.all(ModBlock.box(3.0, 0.0, 8.0, 13.0, 13.0, 16.0));
   private static final VoxelShape SHAPE_NS = Shapes.box(0.1875, 0.0, 0.25, 0.8125, 0.8125, 0.75);
   private static final VoxelShape SHAPE_EW = Shapes.box(0.25, 0.0, 0.1875, 0.75, 0.8125, 0.8125);

   public RadioSpeakerBlock(Properties properties) {
      super(properties);
      this.registerDefaultState((BlockState)((BlockState)((BlockState)this.stateDefinition.any()).setValue(FACING, Direction.NORTH)).setValue(WALL, Boolean.FALSE));
   }

   protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
      builder.add(new Property[]{FACING, WALL});
   }

   public BlockState getStateForPlacement(BlockPlaceContext context) {
      Direction face = context.getClickedFace();
      return face.getAxis().isHorizontal()
         ? (BlockState)((BlockState)this.defaultBlockState().setValue(FACING, face)).setValue(WALL, Boolean.TRUE)
         : (BlockState)((BlockState)this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite())).setValue(WALL, Boolean.FALSE);
   }

   public BlockState rotate(BlockState state, Rotation rotation) {
      return (BlockState)state.setValue(FACING, rotation.rotate((Direction)state.getValue(FACING)));
   }

   public BlockState mirror(BlockState state, Mirror mirror) {
      return state.rotate(mirror.getRotation((Direction)state.getValue(FACING)));
   }

   public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      if ((Boolean)state.getValue(WALL)) {
         return WALL_SHAPES[((Direction)state.getValue(FACING)).get2DDataValue()];
      } else {
         return ((Direction)state.getValue(FACING)).getAxis() == Axis.Z ? SHAPE_NS : SHAPE_EW;
      }
   }

   public RenderShape getRenderShape(BlockState state) {
      return RenderShape.MODEL;
   }

   @Nullable
   public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
      return new RadioSpeakerBlockEntity(pos, state);
   }

   public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
      super.setPlacedBy(level, pos, state, placer, stack);
      if (!level.isClientSide) {
         Player player = placer instanceof Player p ? p : null;
         BlockPos radio = RadioSpeakerItem.getLink(stack);
         if (radio == null) {
            tell(player, Component.translatable("message.beautifuldecor.radio.speaker_unlinked"));
         } else {
            ResourceLocation dim = RadioSpeakerItem.getLinkDimension(stack);
            if (dim != null && !dim.equals(level.dimension().location())) {
               tell(player, Component.translatable("message.beautifuldecor.radio.other_dimension"));
            } else {
               if (level.getBlockEntity(pos) instanceof RadioSpeakerBlockEntity be) {
                  be.setRadio(radio);
               }

               tell(
                  player,
                  Component.translatable("message.beautifuldecor.radio.speaker_ready", new Object[]{radio.getX(), radio.getY(), radio.getZ()})
               );
            }
         }
      }
   }

   private static void tell(@Nullable Player player, Component message) {
      if (player != null) {
         player.displayClientMessage(message, true);
      }
   }

   public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      if (player.getItemInHand(hand).getItem() instanceof RadioSpeakerItem) {
         return InteractionResult.PASS;
      } else {
         if (!level.isClientSide && level.getBlockEntity(pos) instanceof RadioSpeakerBlockEntity be) {
            BlockPos radio = be.getRadio();
            if (radio == null) {
               player.displayClientMessage(Component.translatable("message.beautifuldecor.radio.speaker_unlinked"), true);
            } else {
               RadioEntry entry = level instanceof ServerLevel sl ? RadioHub.get(sl).find(radio) : null;
               String now = entry != null && !entry.url().isEmpty() ? entry.name() + (entry.on() ? "" : " (off)") : "-";
               player.displayClientMessage(
                  Component.translatable("message.beautifuldecor.radio.speaker_status", new Object[]{radio.getX(), radio.getY(), radio.getZ(), now}),
                  true
               );
            }
         }

         return InteractionResult.sidedSuccess(level.isClientSide);
      }
   }
}

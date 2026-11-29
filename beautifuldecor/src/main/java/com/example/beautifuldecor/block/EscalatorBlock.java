package com.example.beautifuldecor.block;

import com.example.beautifuldecor.init.ModSounds;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class EscalatorBlock extends Block {
   public static final EnumProperty<EscalatorBlock.Side> SIDE = EnumProperty.create("side", EscalatorBlock.Side.class);
   public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
   public static final EnumProperty<EscalatorBlock.Shape> SHAPE = EnumProperty.create("shape", EscalatorBlock.Shape.class);
   public static final BooleanProperty REVERSE = BooleanProperty.create("reverse");
   public static final IntegerProperty SPEED = IntegerProperty.create("speed", 1, 5);
   public static final IntegerProperty AD = IntegerProperty.create("ad", 0, 7);
   public static final int MAX_CHAIN = 600;
   private static final double[] TERMINAL = new double[]{0.0125, 0.0156, 0.0208, 0.031, 0.0625};
   private static final VoxelShape[][][] SHAPES = new VoxelShape[4][2][3];
   private static final Direction[] ORDER = new Direction[]{Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};

   private static VoxelShape turn(int f, double x1, double y1, double z1, double x2, double y2, double z2) {
      double a1;
      double a2;
      double b1;
      double b2;
      switch (f) {
         case 1:
            a1 = 16.0 - z2;
            a2 = 16.0 - z1;
            b1 = x1;
            b2 = x2;
            break;
         case 2:
            a1 = 16.0 - x2;
            a2 = 16.0 - x1;
            b1 = 16.0 - z2;
            b2 = 16.0 - z1;
            break;
         case 3:
            a1 = z1;
            a2 = z2;
            b1 = 16.0 - x2;
            b2 = 16.0 - x1;
            break;
         default:
            a1 = x1;
            a2 = x2;
            b1 = z1;
            b2 = z2;
      }

      return Shapes.box(a1 / 16.0, y1 / 16.0, b1 / 16.0, a2 / 16.0, y2 / 16.0, b2 / 16.0);
   }

   public EscalatorBlock(Properties properties) {
      super(properties);
      this.registerDefaultState(
         (BlockState)((BlockState)((BlockState)((BlockState)((BlockState)((BlockState)((BlockState)this.stateDefinition.any()).setValue(FACING, Direction.NORTH))
                        .setValue(SHAPE, EscalatorBlock.Shape.FLAT))
                     .setValue(REVERSE, false))
                  .setValue(SPEED, 3))
               .setValue(AD, 0))
            .setValue(SIDE, EscalatorBlock.Side.SINGLE)
      );
   }

   protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
      builder.add(new Property[]{FACING, SHAPE, REVERSE, SPEED, AD, SIDE});
   }

   private static boolean isPiece(BlockGetter level, BlockPos pos, Direction f) {
      BlockState s = level.getBlockState(pos);
      return s.getBlock() instanceof EscalatorBlock && s.getValue(FACING) == f;
   }

   public static EscalatorBlock.Shape shapeFor(BlockGetter level, BlockPos pos, Direction f) {
      boolean ahead = isPiece(level, pos.relative(f), f);
      boolean aheadUp = isPiece(level, pos.relative(f).above(), f);
      return !ahead && aheadUp ? EscalatorBlock.Shape.UP : EscalatorBlock.Shape.FLAT;
   }

   private static void refresh(Level level, BlockPos pos, Direction f) {
      BlockPos back = pos.relative(f.getOpposite());

      for (BlockPos p : new BlockPos[]{pos, back, back.below()}) {
         BlockState s = level.getBlockState(p);
         if (s.getBlock() instanceof EscalatorBlock && s.getValue(FACING) == f) {
            EscalatorBlock.Shape want = shapeFor(level, p, f);
            if (s.getValue(SHAPE) != want) {
               level.setBlock(p, (BlockState)s.setValue(SHAPE, want), 2);
            }
         }
      }
   }

   public BlockState getStateForPlacement(BlockPlaceContext context) {
      Direction f = context.getHorizontalDirection();
      BlockPos pos = context.getClickedPos();
      Level level = context.getLevel();
      if (!level.getBlockState(pos.relative(f.getClockWise())).canBeReplaced(context)) {
         return null;
      } else {
         BlockState st = (BlockState)((BlockState)((BlockState)((BlockState)this.defaultBlockState().setValue(FACING, f)).setValue(SIDE, EscalatorBlock.Side.LEFT))
               .setValue(SHAPE, shapeFor(level, pos, f)))
            .setValue(AD, Math.floorMod(pos.getX() + pos.getZ() + 2 * pos.getY(), 8));

         for (BlockPos n : new BlockPos[]{pos.relative(f.getOpposite()), pos.relative(f.getOpposite()).below(), pos.relative(f), pos.relative(f).above()}) {
            BlockState s = level.getBlockState(n);
            if (s.getBlock() instanceof EscalatorBlock && s.getValue(FACING) == f) {
               return (BlockState)((BlockState)st.setValue(REVERSE, (Boolean)s.getValue(REVERSE))).setValue(SPEED, (Integer)s.getValue(SPEED));
            }
         }

         return st;
      }
   }

   public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
      if (state.getValue(SIDE) == EscalatorBlock.Side.LEFT) {
         Direction f = (Direction)state.getValue(FACING);
         BlockPos r = pos.relative(f.getClockWise());
         level.setBlock(
            r,
            (BlockState)((BlockState)((BlockState)state.setValue(SIDE, EscalatorBlock.Side.RIGHT)).setValue(SHAPE, shapeFor(level, r, f)))
               .setValue(AD, Math.floorMod(r.getX() + r.getZ() + 2 * r.getY(), 8)),
            3
         );
      }
   }

   public BlockState updateShape(BlockState state, Direction dir, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
      EscalatorBlock.Side side = (EscalatorBlock.Side)state.getValue(SIDE);
      if (side != EscalatorBlock.Side.SINGLE) {
         Direction f = (Direction)state.getValue(FACING);
         Direction toSibling = side == EscalatorBlock.Side.LEFT ? f.getClockWise() : f.getCounterClockWise();
         if (dir == toSibling
            && (
               !(neighbor.getBlock() instanceof EscalatorBlock)
                  || neighbor.getValue(FACING) != f
                  || neighbor.getValue(SIDE) != (side == EscalatorBlock.Side.LEFT ? EscalatorBlock.Side.RIGHT : EscalatorBlock.Side.LEFT)
            )) {
            return Blocks.AIR.defaultBlockState();
         }
      }

      return super.updateShape(state, dir, neighbor, level, pos, neighborPos);
   }

   public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
      if (!level.isClientSide && !player.isCreative() && state.getValue(SIDE) == EscalatorBlock.Side.RIGHT) {
         Block.popResource(level, pos, new ItemStack(this.asItem()));
      }

      super.playerWillDestroy(level, pos, state, player);
   }

   public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
      if (!level.isClientSide && !old.is(this)) {
         refresh(level, pos, (Direction)state.getValue(FACING));
      }

      super.onPlace(state, level, pos, old, moving);
   }

   public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
      super.onRemove(state, level, pos, newState, moving);
      if (!level.isClientSide && !(newState.getBlock() instanceof EscalatorBlock)) {
         refresh(level, pos, (Direction)state.getValue(FACING));
      }
   }

   public static Set<BlockPos> chain(Level level, BlockPos start) {
      BlockState first = level.getBlockState(start);
      Set<BlockPos> seen = new HashSet<>();
      if (!(first.getBlock() instanceof EscalatorBlock)) {
         return seen;
      } else {
         Direction f = (Direction)first.getValue(FACING);
         ArrayDeque<BlockPos> todo = new ArrayDeque<>();
         todo.add(start);
         seen.add(start);

         while (!todo.isEmpty() && seen.size() < 600) {
            BlockPos p = todo.poll();
            BlockState ps = level.getBlockState(p);
            EscalatorBlock.Side sd = (EscalatorBlock.Side)ps.getValue(SIDE);
            BlockPos sibling = sd == EscalatorBlock.Side.LEFT ? p.relative(f.getClockWise()) : (sd == EscalatorBlock.Side.RIGHT ? p.relative(f.getCounterClockWise()) : p);

            for (BlockPos n : new BlockPos[]{
               p.relative(f), p.relative(f).above(), p.relative(f.getOpposite()), p.relative(f.getOpposite()).below(), sibling
            }) {
               if (!seen.contains(n) && isPiece(level, n, f) && sameWidth(level, p, n, sd)) {
                  seen.add(n);
                  todo.add(n);
               }
            }
         }

         return seen;
      }
   }

   private static boolean sameWidth(Level level, BlockPos from, BlockPos to, EscalatorBlock.Side fromSide) {
      EscalatorBlock.Side other = (EscalatorBlock.Side)level.getBlockState(to).getValue(SIDE);
      if (fromSide != EscalatorBlock.Side.SINGLE && other != EscalatorBlock.Side.SINGLE) {
         Direction f = (Direction)level.getBlockState(from).getValue(FACING);
         boolean sibling = to.equals(fromSide == EscalatorBlock.Side.LEFT ? from.relative(f.getClockWise()) : from.relative(f.getCounterClockWise()));
         return sibling ? other != fromSide : other == fromSide;
      } else {
         return fromSide == other;
      }
   }

   private static int dirIndex(Direction f) {
      return f == Direction.EAST ? 1 : (f == Direction.SOUTH ? 2 : (f == Direction.WEST ? 3 : 0));
   }

   public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return SHAPES[dirIndex((Direction)state.getValue(FACING))][state.getValue(SHAPE) == EscalatorBlock.Shape.UP ? 1 : 0][((EscalatorBlock.Side)state.getValue(
            SIDE
         ))
         .ordinal()];
   }

   public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return this.getShape(state, level, pos, context);
   }

   public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
      boolean player = entity instanceof Player;
      if (level.isClientSide == player) {
         boolean living = entity instanceof LivingEntity;
         if (living || entity instanceof ItemEntity || entity instanceof ExperienceOrb) {
            if (!entity.isShiftKeyDown()) {
               Direction dir = state.getValue(REVERSE) ? ((Direction)state.getValue(FACING)).getOpposite() : (Direction)state.getValue(FACING);
               double vt = TERMINAL[Mth.clamp((Integer)state.getValue(SPEED), 1, 5) - 1];
               Vec3 motion = entity.getDeltaMovement();
               if (living) {
                  double push = vt / 1.2 * (state.getValue(SHAPE) == EscalatorBlock.Shape.UP ? 1.18 : 1.0);
                  entity.setDeltaMovement(motion.x + dir.getStepX() * push, motion.y, motion.z + dir.getStepZ() * push);
               } else {
                  entity.setDeltaMovement(dir.getStepX() * vt * 1.7, motion.y, dir.getStepZ() * vt * 1.7);
               }
            }
         }
      }
   }

   public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
      if (random.nextInt(48) == 0) {
         level.playLocalSound(
            pos.getX() + 0.5,
            pos.getY() + 0.5,
            pos.getZ() + 0.5,
            (SoundEvent)ModSounds.ESCALATOR_HUM.get(),
            SoundSource.BLOCKS,
            0.18F,
            0.85F + ((Integer)state.getValue(SPEED)).intValue() * 0.06F,
            false
         );
      }
   }

   public BlockState rotate(BlockState state, Rotation rotation) {
      return (BlockState)state.setValue(FACING, rotation.rotate((Direction)state.getValue(FACING)));
   }

   public BlockState mirror(BlockState state, Mirror mirror) {
      return state.rotate(mirror.getRotation((Direction)state.getValue(FACING)));
   }

   public boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
      return true;
   }

   static {
      for (int f = 0; f < 4; f++) {
         for (int side = 0; side < 3; side++) {
            boolean wl = side != 2;
            boolean wr = side != 1;
            VoxelShape flat = turn(f, 0.0, 0.0, 0.0, 16.0, 2.0, 16.0);
            if (wl) {
               flat = Shapes.or(flat, turn(f, 0.0, 0.0, 0.0, 2.0, 24.0, 16.0));
            }

            if (wr) {
               flat = Shapes.or(flat, turn(f, 14.0, 0.0, 0.0, 16.0, 24.0, 16.0));
            }

            SHAPES[f][0][side] = flat.optimize();
            VoxelShape up = Shapes.empty();

            for (int i = 0; i < 8; i++) {
               double z1 = 16 - 2 * (i + 1);
               double z2 = 16 - 2 * i;
               double top = 4 + 2 * i;
               up = Shapes.or(up, turn(f, 0.0, 0.0, z1, 16.0, top, z2));
               if (wl) {
                  up = Shapes.or(up, turn(f, 0.0, 0.0, z1, 2.0, Math.min(32.0, top + 22.0), z2));
               }

               if (wr) {
                  up = Shapes.or(up, turn(f, 14.0, 0.0, z1, 16.0, Math.min(32.0, top + 22.0), z2));
               }
            }

            SHAPES[f][1][side] = up.optimize();
         }
      }
   }

   public static enum Shape implements StringRepresentable {
      FLAT("flat"),
      UP("up");

      private final String name;

      private Shape(String name) {
         this.name = name;
      }

      public String getSerializedName() {
         return this.name;
      }
   }

   public static enum Side implements StringRepresentable {
      SINGLE("single"),
      LEFT("left"),
      RIGHT("right");

      private final String name;

      private Side(String name) {
         this.name = name;
      }

      public String getSerializedName() {
         return this.name;
      }
   }
}

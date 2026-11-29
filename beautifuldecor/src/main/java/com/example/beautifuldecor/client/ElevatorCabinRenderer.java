package com.example.beautifuldecor.client;

import com.example.beautifuldecor.entity.ElevatorCabinEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public class ElevatorCabinRenderer extends EntityRenderer<ElevatorCabinEntity> {
   public ElevatorCabinRenderer(Context context) {
      super(context);
      this.shadowRadius = 0.0F;
   }

   public void render(ElevatorCabinEntity cabin, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
      if (cabin.isReady() && !cabin.isLanded()) {
         BlockRenderDispatcher dispatcher = Minecraft.getInstance().getBlockRenderer();
         Level level = cabin.level();
         int sx = cabin.getSizeX();
         int sz = cabin.getSizeZ();
         int[] cells = cabin.getCells();
         double cornerX = Mth.lerp(partialTick, cabin.xo, cabin.getX()) - sx / 2.0;
         double cornerY = Mth.lerp(partialTick, cabin.yo, cabin.getY());
         double cornerZ = Mth.lerp(partialTick, cabin.zo, cabin.getZ()) - sz / 2.0;
         MutableBlockPos at = new MutableBlockPos();

         for (int index : cabin.getDrawList()) {
            int x = index % sx;
            int rest = index / sx;
            int z = rest % sz;
            int y = rest / sz;
            BlockState state = cabin.paletteState(cells[index]);
            at.set(Mth.floor(cornerX + x + 0.5), Mth.floor(cornerY + y + 0.5), Mth.floor(cornerZ + z + 0.5));
            int light = packedLight;
            if (level != null) {
               if (level.getBlockState(at) == state) {
                  continue;
               }

               light = LevelRenderer.getLightColor(level, at);
            }

            poseStack.pushPose();
            poseStack.translate(x - sx / 2.0, y, z - sz / 2.0);
            dispatcher.renderSingleBlock(state, poseStack, bufferSource, light, OverlayTexture.NO_OVERLAY);
            poseStack.popPose();
         }

         super.render(cabin, entityYaw, partialTick, poseStack, bufferSource, packedLight);
      }
   }

   public ResourceLocation getTextureLocation(ElevatorCabinEntity cabin) {
      return InventoryMenu.BLOCK_ATLAS;
   }
}

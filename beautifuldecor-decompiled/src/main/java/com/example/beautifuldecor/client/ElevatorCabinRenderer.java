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
      this.f_114477_ = 0.0F;
   }

   public void render(ElevatorCabinEntity cabin, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
      if (cabin.isReady() && !cabin.isLanded()) {
         BlockRenderDispatcher dispatcher = Minecraft.m_91087_().m_91289_();
         Level level = cabin.m_9236_();
         int sx = cabin.getSizeX();
         int sz = cabin.getSizeZ();
         int[] cells = cabin.getCells();
         double cornerX = Mth.m_14139_(partialTick, cabin.f_19854_, cabin.m_20185_()) - sx / 2.0;
         double cornerY = Mth.m_14139_(partialTick, cabin.f_19855_, cabin.m_20186_());
         double cornerZ = Mth.m_14139_(partialTick, cabin.f_19856_, cabin.m_20189_()) - sz / 2.0;
         MutableBlockPos at = new MutableBlockPos();

         for (int index : cabin.getDrawList()) {
            int x = index % sx;
            int rest = index / sx;
            int z = rest % sz;
            int y = rest / sz;
            BlockState state = cabin.paletteState(cells[index]);
            at.m_122178_(Mth.m_14107_(cornerX + x + 0.5), Mth.m_14107_(cornerY + y + 0.5), Mth.m_14107_(cornerZ + z + 0.5));
            int light = packedLight;
            if (level != null) {
               if (level.m_8055_(at) == state) {
                  continue;
               }

               light = LevelRenderer.m_109541_(level, at);
            }

            poseStack.m_85836_();
            poseStack.m_85837_(x - sx / 2.0, y, z - sz / 2.0);
            dispatcher.m_110912_(state, poseStack, bufferSource, light, OverlayTexture.f_118083_);
            poseStack.m_85849_();
         }

         super.m_7392_(cabin, entityYaw, partialTick, poseStack, bufferSource, packedLight);
      }
   }

   public ResourceLocation getTextureLocation(ElevatorCabinEntity cabin) {
      return InventoryMenu.f_39692_;
   }
}

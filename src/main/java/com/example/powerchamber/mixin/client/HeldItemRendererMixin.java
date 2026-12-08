package com.example.powerchamber.mixin.client;

import com.example.powerchamber.item.ModItems;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.UseAction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(HeldItemRenderer.class)
public abstract class HeldItemRendererMixin {
    // Keep the third-person two-handed bow pose, but hold the first-person gun
    // level instead of applying vanilla bow stretching and rotation.
    @Redirect(method = "renderFirstPersonItem", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/item/ItemStack;getUseAction()Lnet/minecraft/util/UseAction;"))
    private UseAction powerchamber$steadyGunPose(ItemStack stack) {
        return stack.isOf(ModItems.POWER_CHAMBER) ? UseAction.NONE : stack.getUseAction();
    }
}

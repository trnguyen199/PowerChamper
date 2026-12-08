package com.example.powerchamber;

import com.example.powerchamber.client.BlastSmokeParticle;
import com.example.powerchamber.client.CameraShake;
import com.example.powerchamber.client.ChargeEffects;
import com.example.powerchamber.client.ChargeHud;
import com.example.powerchamber.client.ChargeZoom;
import com.example.powerchamber.client.EnergyMoteParticle;
import com.example.powerchamber.client.PowerChamberConfigScreen;
import com.example.powerchamber.effect.ModParticles;
import com.example.powerchamber.entity.ModEntities;
import com.example.powerchamber.item.ModItems;
import com.example.powerchamber.network.CameraShakePayload;
import com.example.powerchamber.network.CycleModePayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.item.ModelPredicateProviderRegistry;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.entity.FlyingItemEntityRenderer;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

public final class PowerChamberClient implements ClientModInitializer {
    private static KeyBinding cycleModeKey;
    private static KeyBinding openConfigKey;

    @Override
    public void onInitializeClient() {
        EntityRendererRegistry.register(ModEntities.POWER_PROJECTILE, FlyingItemEntityRenderer::new);
        ParticleFactoryRegistry.getInstance().register(ModParticles.ENERGY_GREEN,
                sprites -> new EnergyMoteParticle.Factory(sprites, 0.2F, 1.0F, 0.5F));
        ParticleFactoryRegistry.getInstance().register(ModParticles.ENERGY_GOLD,
                sprites -> new EnergyMoteParticle.Factory(sprites, 1.0F, 0.75F, 0.08F));
        ParticleFactoryRegistry.getInstance().register(ModParticles.ENERGY_RED,
                sprites -> new EnergyMoteParticle.Factory(sprites, 1.0F, 0.12F, 0.05F));
        ParticleFactoryRegistry.getInstance().register(ModParticles.BLAST_SMOKE, BlastSmokeParticle.Factory::new);

        cycleModeKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.powerchamber.cycle_mode",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_R,
                "category.powerchamber.keys"
        ));

        openConfigKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.powerchamber.open_config",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_O,
                "category.powerchamber.keys"
        ));

        ClientPlayNetworking.registerGlobalReceiver(CameraShakePayload.ID, (payload, context) ->
                context.client().execute(() -> CameraShake.addImpactShake(
                        new Vec3d(payload.x(), payload.y(), payload.z()),
                        payload.intensity(),
                        payload.durationTicks()
                )));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (cycleModeKey.wasPressed()) {
                if (client.player != null && !client.player.isUsingItem()
                        && (client.player.getMainHandStack().isOf(ModItems.POWER_CHAMBER)
                        || client.player.getOffHandStack().isOf(ModItems.POWER_CHAMBER))) {
                    ClientPlayNetworking.send(new CycleModePayload());
                }
            }
            while (openConfigKey.wasPressed()) {
                if (client.currentScreen == null) {
                    client.setScreen(new PowerChamberConfigScreen(null));
                }
            }
        });

        ClientTickEvents.END_CLIENT_TICK.register(ChargeEffects::tick);
        ClientTickEvents.END_CLIENT_TICK.register(ChargeZoom::tick);
        ClientTickEvents.END_CLIENT_TICK.register(CameraShake::tick);
        HudRenderCallback.EVENT.register(ChargeHud::render);

        ModelPredicateProviderRegistry.register(ModItems.POWER_CHAMBER, PowerChamberMod.id("charge"),
                (stack, world, entity, seed) -> entity != null && entity.isUsingItem()
                        && entity.getActiveItem() == stack
                        ? GunTuning.chargeProgress(entity.getItemUseTime(), GunTuning.getFiringMode(stack))
                        : 0);
    }
}

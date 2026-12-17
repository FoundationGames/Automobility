package io.github.foundationgames.automobility.fabric;

import io.github.foundationgames.automobility.fabric.block.render.FabricSlopeModels;
import io.github.foundationgames.automobility.recipe.AutoMechanicRecipes;
import io.github.foundationgames.automobility.recipe.AutoMechanicTableRecipe;
import net.fabricmc.fabric.api.client.rendering.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.recipe.v1.sync.ClientRecipeSynchronizedEvent;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;

import io.github.foundationgames.automobility.AutomobilityClient;
import io.github.foundationgames.automobility.block.AutomobilityBlocks;
import io.github.foundationgames.automobility.entity.AutomobileEntity;
import io.github.foundationgames.automobility.fabric.resource.FabricAutomobileModels;
import io.github.foundationgames.automobility.fabric.resource.FabricObjLoader;
import io.github.foundationgames.automobility.particle.AutomobilityParticles;
import io.github.foundationgames.automobility.particle.DriftSmokeParticle;
import io.github.foundationgames.automobility.platform.Platform;
import io.github.foundationgames.automobility.screen.AutomobileHud;
import io.github.foundationgames.automobility.screen.MenuScreenRegistrar;
import io.github.foundationgames.automobility.util.Eventual;
import io.github.foundationgames.automobility.util.TriFunc;
import io.github.foundationgames.automobility.util.network.AutomobilityPacketPayload;
import io.github.foundationgames.automobility.util.network.ClientPackets;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackType;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;

public class AutomobilityClientFabric implements ClientModInitializer {
    private static boolean wasRidingAutomobile = false;

    @Override
    public void onInitializeClient() {
        FabricPlatform.init();

        AutomobilityClient.init();

        AutomobilityClient.initMenuScreens(new MenuScreenRegistrar() {
            @Override
            public <T extends AbstractContainerMenu, U extends Screen & MenuAccess<T>> void accept(
                    Eventual<MenuType<T>> type, TriFunc<T, Inventory, Component, U> factory) {
                MenuScreens.register(type.require(), factory::apply);
            }
        });

        ClientPlayNetworking.registerGlobalReceiver(AutomobilityPacketPayload.TYPE, (payload, context) ->
                ClientPackets.CLIENTBOUND_HANDLERS.getOrDefault(payload.id(), (x,y)->{}).accept(context.client(), payload.buf()));

        ParticleFactoryRegistry.getInstance().register(AutomobilityParticles.DRIFT_SMOKE.require(), DriftSmokeParticle.Factory::new);
        HudRenderCallback.EVENT.register((pose, tickDelta) -> {
            var player = Minecraft.getInstance().player;
            if (player.getVehicle() instanceof AutomobileEntity auto) {
                AutomobileHud.render(pose, player, auto, tickDelta.getGameTimeDeltaTicks());
            }
        });

        ColorProviderRegistry.BLOCK.register(AutomobilityClient.GRASS_COLOR, AutomobilityBlocks.GRASS_OFF_ROAD.require());

        FabricSlopeModels.register();

        ClientRecipeSynchronizedEvent.EVENT.register((client, recipes) ->
                AutoMechanicRecipes.setClientRecipes(recipes.getAllOfType(AutoMechanicTableRecipe.TYPE)));

        ClientTickEvents.START_WORLD_TICK.register(world -> {
            boolean isRidingAutomobile = Minecraft.getInstance().player != null &&
                    Minecraft.getInstance().player.getVehicle() instanceof AutomobileEntity;

            if (wasRidingAutomobile && !isRidingAutomobile) {
                var con = Platform.get().controller();

                con.updateMaxChargeRumbleState(false);
                con.updateOffRoadRumbleState(false);
                con.updateBoostingRumbleState(false, 0);
            }

            wasRidingAutomobile = isRidingAutomobile;
        });

        BlockRenderLayerMap.putBlock(AutomobilityBlocks.LAUNCH_GEL.require(), ChunkSectionLayer.TRANSLUCENT);
        BlockRenderLayerMap.putBlock(AutomobilityBlocks.AUTOMOBILE_ASSEMBLER.require(), ChunkSectionLayer.CUTOUT);
        BlockRenderLayerMap.putBlock(AutomobilityBlocks.AUTOMOBILE_PRESSURE_PLATE.require(), ChunkSectionLayer.CUTOUT);
        BlockRenderLayerMap.putBlock(AutomobilityBlocks.SLOPE.require(), ChunkSectionLayer.TRANSLUCENT);
        BlockRenderLayerMap.putBlock(AutomobilityBlocks.STEEP_SLOPE.require(), ChunkSectionLayer.TRANSLUCENT);
        BlockRenderLayerMap.putBlock(AutomobilityBlocks.SLOPE_WITH_DASH_PANEL.require(), ChunkSectionLayer.TRANSLUCENT);
        BlockRenderLayerMap.putBlock(AutomobilityBlocks.STEEP_SLOPE_WITH_DASH_PANEL.require(), ChunkSectionLayer.TRANSLUCENT);

        ResourceManagerHelper.get(PackType.CLIENT_RESOURCES).registerReloadListener(FabricAutomobileModels.INSTANCE);
        ResourceManagerHelper.get(PackType.CLIENT_RESOURCES).registerReloadListener(FabricObjLoader.INSTANCE);
    }
}

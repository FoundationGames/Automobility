package io.github.foundationgames.automobility.fabric;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.brigadier.CommandDispatcher;
import io.github.foundationgames.automobility.controller.AutomobileController;
import io.github.foundationgames.automobility.fabric.controller.controlify.ControlifyController;
import io.github.foundationgames.automobility.platform.Platform;
import io.github.foundationgames.automobility.util.AUtils;
import io.github.foundationgames.automobility.util.HexCons;
import io.github.foundationgames.automobility.util.network.AutomobilityPacketPayload;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.BuiltinItemRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.fabricmc.fabric.mixin.object.builder.client.ModelPredicateProviderRegistrySpecificAccessor;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.color.block.BlockColor;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.item.ItemPropertyFunction;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataSerializer;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.nio.file.Path;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Supplier;

public class FabricPlatform implements Platform {
    private static final FabricPlatform INSTANCE = new FabricPlatform();

    private AutomobileController automobileController = null;

    public static void init() {
        Platform.init(INSTANCE);
    }

    @Override
    public CreativeModeTab creativeTab(Identifier rl, Supplier<ItemStack> icon, CreativeModeTab.DisplayItemsGenerator displayItemsGenerator) {
        return FabricItemGroup.builder()
                .icon(icon)
                .title(Component.translatable("itemGroup." + rl.getNamespace() + "." + rl.getPath()))
                .displayItems(displayItemsGenerator)
                .build();
    }

    @Override
    public void builtinItemRenderer(Item item, HexCons<ItemStack, ItemDisplayContext, PoseStack, MultiBufferSource, Integer, Integer> renderer) {
        BuiltinItemRendererRegistry.INSTANCE.register(item, renderer::accept);
    }

    @Override
    public void itemModelPredicate(Item item, Identifier id, ItemPropertyFunction predicate) {
        ModelPredicateProviderRegistrySpecificAccessor.callRegister(item, id, predicate::call);
    }

    @Override
    public <T extends AbstractContainerMenu> MenuType<T> menuType(BiFunction<Integer, Inventory, T> factory) {
        return new MenuType<>(factory::apply, FeatureFlags.DEFAULT_FLAGS);
    }

    @Override
    public @Nullable BlockColor blockColor(BlockState state) {
        return ColorProviderRegistry.BLOCK.get(state.getBlock());
    }

    @Override
    public <T extends BlockEntity> BlockEntityType<T> blockEntity(BiFunction<BlockPos, BlockState, T> factory, Block... blocks) {
        return FabricBlockEntityTypeBuilder.create(factory::apply, blocks).build();
    }

    @Override
    public <T extends BlockEntity> void blockEntityRenderer(BlockEntityType<T> type, Function<BlockEntityRendererProvider.Context, BlockEntityRenderer<T>> provider) {
        BlockEntityRendererRegistry.register(type, provider::apply);
    }

    @Override
    public void serverSendPacket(ServerPlayer player, Identifier rl, FriendlyByteBuf buf) {
        ServerPlayNetworking.send(player, new AutomobilityPacketPayload(rl, AUtils.arrayOf(buf)));
    }

    @Override
    public void clientSendPacket(Identifier rl, FriendlyByteBuf buf) {
        ClientPlayNetworking.send(new AutomobilityPacketPayload(rl, AUtils.arrayOf(buf)));
    }

    @Override
    public <T extends Entity> EntityType<T> entityType(MobCategory category, BiFunction<EntityType<?>, Level, T> factory, EntityDimensions size, int updateRate, int updateRange, boolean internal, String key) {
        var builder = EntityType.Builder.of(factory::apply, category).sized(size.width(), size.height()).eyeHeight(size.eyeHeight()).updateInterval(updateRate).clientTrackingRange(updateRange);
        if (internal) {
            builder.noSave().noSummon();
        }
        return builder.build();
    }

    @Override
    public <T extends Entity> void entityRenderer(EntityType<T> entity, Function<EntityRendererProvider.Context, EntityRenderer<T>> factory) {
        EntityRendererRegistry.register(entity, factory::apply);
    }

    @Override
    public void registerDataSerializer(Identifier id, EntityDataSerializer<?> serializer) {
        EntityDataSerializers.registerSerializer(serializer);
    }

    @Override
    public void registerClientCommand(BiConsumer<CommandDispatcher<SharedSuggestionProvider>, CommandBuildContext> callback) {
        ClientCommandRegistrationCallback.EVENT.register((d, r) -> callback.accept((CommandDispatcher) d, r));
    }

    @Override
    public SimpleParticleType simpleParticleType(boolean z) {
        return FabricParticleTypes.simple(z);
    }

    @Override
    public AutomobileController controller() {
        if (automobileController == null) {
            if (FabricLoader.getInstance().isModLoaded("controlify")) {
                automobileController = new ControlifyController();
            } else {
                automobileController = AutomobileController.INCOMPATIBLE;
            }
        }

        return automobileController;
    }

    @Override
    public Path getGameDir() {
        return FabricLoader.getInstance().getGameDir();
    }
}

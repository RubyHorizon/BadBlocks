package net.rubyhorizon.badblocks.fabric;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.*;
import net.minecraft.world.entity.*;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;

public final class BlockEntities {
    public static final Identifier ID=Identifier.fromNamespaceAndPath("badblocks","living_block");
    public static final ResourceKey<EntityType<?>> KEY=ResourceKey.create(Registries.ENTITY_TYPE,ID);
    public static final EntityType<BlockMob> LIVING_BLOCK=Registry.register(BuiltInRegistries.ENTITY_TYPE,ID,
        EntityType.Builder.<BlockMob>of(BlockMob::new,MobCategory.MONSTER)
            .sized(.9f,1.5f).clientTrackingRange(10).build(KEY));
    static {
        FabricDefaultAttributeRegistry.register(LIVING_BLOCK,BlockMob.attributes());
    }
    public static void initialize(){}
    private BlockEntities(){}
}

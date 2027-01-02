package com.theswarm;

import com.theswarm.entity.Broodheart;
import com.theswarm.entity.SwarmMob;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** What the defenders can make from the swarm, and use against it. */
public final class Arsenal {
    private Arsenal() {}

    public static final DeferredRegister<ArmorMaterial> MATERIALS =
            DeferredRegister.create(Registries.ARMOR_MATERIAL, TheSwarm.ID);

    public static final DeferredItem<Item> CHITIN_SHARD = Registry.ITEMS.registerSimpleItem("chitin_shard");
    public static final DeferredItem<Item> BIO_CORE = Registry.ITEMS.registerSimpleItem("bio_core");

    private static final DeferredHolder<ArmorMaterial, ArmorMaterial> CHITIN = MATERIALS.register("chitin",
            () -> new ArmorMaterial(
                    Map.of(ArmorItem.Type.HELMET, 3, ArmorItem.Type.CHESTPLATE, 7, ArmorItem.Type.LEGGINGS, 5,
                            ArmorItem.Type.BOOTS, 3, ArmorItem.Type.BODY, 9),
                    12, SoundEvents.ARMOR_EQUIP_TURTLE, () -> Ingredient.of(CHITIN_SHARD.get()),
                    List.of(new ArmorMaterial.Layer(ResourceLocation.fromNamespaceAndPath(TheSwarm.ID, "chitin"))),
                    1.5F, 0.05F));

    public static final DeferredItem<ArmorItem> HELMET = armor("chitin_helmet", ArmorItem.Type.HELMET);
    public static final DeferredItem<ArmorItem> CHESTPLATE = armor("chitin_chestplate", ArmorItem.Type.CHESTPLATE);
    public static final DeferredItem<ArmorItem> LEGGINGS = armor("chitin_leggings", ArmorItem.Type.LEGGINGS);
    public static final DeferredItem<ArmorItem> BOOTS = armor("chitin_boots", ArmorItem.Type.BOOTS);

    public static final DeferredItem<SwordItem> SCYTHE = Registry.ITEMS.register("scythe_blade",
            () -> new SwordItem(Tiers.DIAMOND, new Item.Properties()
                    .attributes(SwordItem.createAttributes(Tiers.DIAMOND, 4, -2.4F))));

    public static final DeferredItem<Flamer> FLAMER = Registry.ITEMS.register("cleansing_flamer",
            () -> new Flamer(new Item.Properties().durability(600)));

    public static final DeferredItem<Injector> INJECTOR = Registry.ITEMS.register("adrenal_injector",
            () -> new Injector(new Item.Properties().stacksTo(16)));

    public static final DeferredBlock<SkyLance> SKY_LANCE = Registry.BLOCKS.register("sky_lance",
            () -> new SkyLance(BlockBehaviour.Properties.of().strength(3.5F, 12.0F).sound(SoundType.METAL)
                    .mapColor(MapColor.METAL).lightLevel(state -> 7)));
    public static final DeferredItem<BlockItem> SKY_LANCE_ITEM = Registry.ITEMS.registerSimpleBlockItem(SKY_LANCE);

    private static DeferredItem<ArmorItem> armor(String name, ArmorItem.Type type) {
        return Registry.ITEMS.register(name,
                () -> new ArmorItem(CHITIN, type, new Item.Properties().durability(type.getDurability(28))));
    }

    public static void creativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() != CreativeModeTabs.COMBAT) return;
        event.accept(CHITIN_SHARD.get());
        event.accept(BIO_CORE.get());
        event.accept(HELMET.get());
        event.accept(CHESTPLATE.get());
        event.accept(LEGGINGS.get());
        event.accept(BOOTS.get());
        event.accept(SCYTHE.get());
        event.accept(FLAMER.get());
        event.accept(INJECTOR.get());
        event.accept(SKY_LANCE_ITEM.get());
    }

    /** Swarm creatures leave chitin behind; the big ones and the nests also leave bio cores. */
    public static void onDrops(LivingDropsEvent event) {
        LivingEntity dead = event.getEntity();
        if (!(dead instanceof SwarmMob || dead instanceof Broodheart)) return;
        float health = dead.getMaxHealth();
        int shards = dead.getRandom().nextInt(3);
        int cores = 0;
        if (dead instanceof Broodheart || health >= 100) {
            shards += 4;
            cores = health >= 300 ? 4 : 2;
        } else if (health >= 40) {
            shards += 2;
            cores = dead.getRandom().nextInt(3) == 0 ? 1 : 0;
        }
        if (shards > 0) drop(event, new ItemStack(CHITIN_SHARD.get(), shards));
        if (cores > 0) drop(event, new ItemStack(BIO_CORE.get(), cores));
    }

    private static void drop(LivingDropsEvent event, ItemStack stack) {
        LivingEntity dead = event.getEntity();
        event.getDrops().add(new ItemEntity(dead.level(), dead.getX(), dead.getY() + 0.5, dead.getZ(), stack));
    }

    /** Hold to spray fire: burns the swarm and turns infected ground back into dirt. */
    public static class Flamer extends Item {
        private static final double REACH = 7.0;

        public Flamer(Properties properties) {
            super(properties);
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            player.startUsingItem(hand);
            return InteractionResultHolder.consume(player.getItemInHand(hand));
        }

        @Override
        public int getUseDuration(ItemStack stack, LivingEntity user) {
            return 72000;
        }

        @Override
        public UseAnim getUseAnimation(ItemStack stack) {
            return UseAnim.BOW;
        }

        @Override
        public boolean isValidRepairItem(ItemStack stack, ItemStack with) {
            return with.is(CHITIN_SHARD.get());
        }

        @Override
        public void onUseTick(Level level, LivingEntity user, ItemStack stack, int remaining) {
            if (!(level instanceof ServerLevel server)) return;
            Vec3 look = user.getLookAngle();
            Vec3 muzzle = user.getEyePosition().add(look.scale(0.8)).add(0, -0.25, 0);
            for (int i = 0; i < 8; i++) {
                // a particle count of zero makes the offsets act as a velocity
                Vec3 spray = look.add((user.getRandom().nextDouble() - 0.5) * 0.35,
                        (user.getRandom().nextDouble() - 0.5) * 0.35, (user.getRandom().nextDouble() - 0.5) * 0.35);
                server.sendParticles(ParticleTypes.FLAME, muzzle.x, muzzle.y, muzzle.z, 0, spray.x, spray.y, spray.z, 0.6);
            }
            if (remaining % 8 == 0) {
                server.playSound(null, user.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.7F, 0.7F);
                for (LivingEntity target : server.getEntitiesOfClass(LivingEntity.class,
                        user.getBoundingBox().inflate(REACH),
                        e -> (e instanceof SwarmMob || e instanceof Broodheart) && e.isAlive())) {
                    Vec3 to = target.getBoundingBox().getCenter().subtract(user.getEyePosition());
                    double gap = to.length() - target.getBbWidth() * 0.5;
                    if (gap > REACH || to.normalize().dot(look) < 0.85 || !user.hasLineOfSight(target)) continue;
                    target.igniteForSeconds(4);
                    if (user instanceof Player player) target.hurt(level.damageSources().playerAttack(player), 4.0F);
                }
                stack.hurtAndBreak(1, user, LivingEntity.getSlotForHand(user.getUsedItemHand()));
            }
            if (remaining % 4 == 0) {
                for (int step = 2; step <= REACH; step++) {
                    BlockPos centre = BlockPos.containing(user.getEyePosition().add(look.scale(step)));
                    for (BlockPos pos : BlockPos.betweenClosed(centre.offset(-1, -1, -1), centre.offset(1, 1, 1))) {
                        if (server.getBlockState(pos).is(Registry.HIVE_FLESH.get())) {
                            server.setBlockAndUpdate(pos.immutable(), Blocks.DIRT.defaultBlockState());
                            server.sendParticles(ParticleTypes.SMOKE, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5,
                                    4, 0.3, 0.1, 0.3, 0.01);
                        }
                    }
                    if (server.getBlockState(centre).isSolid()) break;
                }
            }
        }
    }

    /** A shot of brood hormones: thirty seconds of speed and strength. */
    public static class Injector extends Item {
        public Injector(Properties properties) {
            super(properties);
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (!level.isClientSide) {
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 600, 1));
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 600, 0));
                player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 160, 0));
                level.playSound(null, player.blockPosition(), SoundEvents.BREWING_STAND_BREW, SoundSource.PLAYERS, 1.0F, 1.6F);
                player.getCooldowns().addCooldown(this, 600);
                if (!player.getAbilities().instabuild) stack.shrink(1);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
        }
    }

    /** The answer to the fleet: fed a bio core under open sky, it shoots ships down. */
    public static class SkyLance extends Block {
        private static final int RECHARGE = 600;
        private static final int SHIPS_PER_SHOT = 2;

        public SkyLance(Properties properties) {
            super(properties);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                BlockHitResult hit) {
            if (!(level instanceof ServerLevel server) || !(player instanceof ServerPlayer user)) {
                return InteractionResult.SUCCESS;
            }
            InvasionData data = InvasionData.get(server);
            long now = server.getGameTime();
            String refusal = null;
            if (server.dimension() != Level.OVERWORLD || data.phase != InvasionData.INVASION) {
                refusal = "The lance finds nothing to aim at. No fleet is overhead.";
            } else if (!server.canSeeSky(pos.above())) {
                refusal = "The lance needs open sky above it.";
            } else if (now < data.lanceReady) {
                refusal = "Recharging: " + (data.lanceReady - now + 19) / 20 + " seconds.";
            } else if (InvasionManager.shipCount(data) <= 0) {
                refusal = "Every ship in range is down. More will arrive with the next pods.";
            } else if (!user.getAbilities().instabuild && !takeCore(user)) {
                refusal = "The lance needs a bio core.";
            }
            if (refusal != null) {
                user.displayClientMessage(Component.literal(refusal).withStyle(ChatFormatting.RED), true);
                return InteractionResult.SUCCESS;
            }
            data.lanceReady = now + RECHARGE;
            data.shipsDown += SHIPS_PER_SHOT;
            data.setDirty();
            for (ServerPlayer watcher : server.players()) {
                for (int y = 1; y <= 90; y++) {
                    server.sendParticles(watcher, ParticleTypes.END_ROD, true, pos.getX() + 0.5, pos.getY() + y,
                            pos.getZ() + 0.5, 3, 0.15, 0.4, 0.15, 0.0);
                }
                server.sendParticles(watcher, ParticleTypes.EXPLOSION_EMITTER, true, pos.getX() + 0.5, pos.getY() + 90,
                        pos.getZ() + 0.5, 3, 5.0, 3.0, 5.0, 0.0);
                watcher.playNotifySound(SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.BLOCKS, 2.0F, 1.4F);
                watcher.playNotifySound(SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 1.0F, 0.5F);
            }
            InvasionManager.shipsHit(server, data);
            return InteractionResult.SUCCESS;
        }

        private static boolean takeCore(Player player) {
            for (ItemStack stack : player.getInventory().items) {
                if (stack.is(BIO_CORE.get())) {
                    stack.shrink(1);
                    return true;
                }
            }
            return false;
        }
    }
}

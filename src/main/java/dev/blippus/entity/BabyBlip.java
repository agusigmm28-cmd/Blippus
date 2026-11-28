package dev.blippus.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundSource;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * A newborn Blip. Owned by the Mudder who hosted it and follows her around.
 *
 * Only what the species notes establish is modelled: no nose, ears or tail, a ~50 cm body,
 * the listed colors with purple rare, and recognition of its Mudder (it follows her).
 * Chirp sounds are vanilla placeholders until real audio exists.
 */
public class BabyBlip extends TamableAnimal {
    public static final int COLOR_LIGHT_GREEN = 0;
    public static final int COLOR_GREEN = 1;
    public static final int COLOR_BLUE = 2;
    public static final int COLOR_PINK = 3;
    public static final int COLOR_DARK_GREEN = 4;
    public static final int COLOR_PURPLE = 5;
    public static final String[] COLOR_NAMES = {
            "light_green", "green", "blue", "pink", "dark_green", "purple"
    };

    private static final EntityDataAccessor<Integer> DATA_COLOR =
            SynchedEntityData.defineId(BabyBlip.class, EntityDataSerializers.INT);

    private int pickupTick;

    public BabyBlip(EntityType<? extends BabyBlip> type, Level level) {
        super(type, level);
    }

    /** Right-click with an empty hand to carry your Blip; sneak to put it down. */
    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand == InteractionHand.MAIN_HAND && player.getItemInHand(hand).isEmpty()
                && isOwnedBy(player) && !isPassenger() && !player.isSecondaryUseActive()
                && player.getPassengers().isEmpty()) {
            if (!level().isClientSide) {
                if (startRiding(player, true)) {
                    pickupTick = tickCount;
                    getNavigation().stop();
                    player.displayClientMessage(Component.translatable("msg.blippus.picked_up"), true);
                    level().playSound(null, blockPosition(), SoundEvents.AXOLOTL_IDLE_AIR, SoundSource.NEUTRAL, 0.6F, 1.9F);
                    if (level() instanceof ServerLevel server) {
                        server.sendParticles(ParticleTypes.HEART, getX(), getY() + 0.7D, getZ(), 4, 0.25D, 0.2D, 0.25D, 0.0D);
                    }
                } else {
                    player.displayClientMessage(Component.translatable("msg.blippus.cant_pick_up"), true);
                }
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        return super.mobInteract(player, hand);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && getVehicle() instanceof Player carrier
                && carrier.isShiftKeyDown() && tickCount - pickupTick > 10) {
            stopRiding();
            carrier.displayClientMessage(Component.translatable("msg.blippus.put_down"), true);
            level().playSound(null, blockPosition(), SoundEvents.AXOLOTL_IDLE_AIR, SoundSource.NEUTRAL, 0.6F, 1.6F);
        }
    }

    /** Sit about chest height on the carrier instead of on top of the head. */
    @Override
    public double getMyRidingOffset() {
        return -0.55D;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return TamableAnimal.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 10.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.28D);
    }

    /** Light green is by far the most common, other greens and blue/pink occasional, purple rare. */
    public static int rollColor(RandomSource random) {
        int roll = random.nextInt(100);
        if (roll < 55) return COLOR_LIGHT_GREEN;
        if (roll < 70) return COLOR_GREEN;
        if (roll < 80) return COLOR_DARK_GREEN;
        if (roll < 89) return COLOR_BLUE;
        if (roll < 97) return COLOR_PINK;
        return COLOR_PURPLE;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new PanicGoal(this, 1.5D));
        this.goalSelector.addGoal(2, new FollowOwnerGoal(this, 1.0D, 5.0F, 2.0F, false));
        this.goalSelector.addGoal(3, new WaterAvoidingRandomStrollGoal(this, 0.7D));
        this.goalSelector.addGoal(4, new LookAtPlayerGoal(this, net.minecraft.world.entity.player.Player.class, 6.0F));
        this.goalSelector.addGoal(5, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_COLOR, COLOR_LIGHT_GREEN);
    }

    public int getColor() {
        return this.entityData.get(DATA_COLOR);
    }

    public void setColor(int color) {
        this.entityData.set(DATA_COLOR, Math.floorMod(color, COLOR_NAMES.length));
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Color", getColor());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setColor(tag.getInt("Color"));
    }

    @Override
    public net.minecraft.world.entity.SpawnGroupData finalizeSpawn(net.minecraft.world.level.ServerLevelAccessor level,
            net.minecraft.world.DifficultyInstance difficulty, net.minecraft.world.entity.MobSpawnType reason,
            @Nullable net.minecraft.world.entity.SpawnGroupData data, @Nullable CompoundTag tag) {
        // Only randomize when spawned from an egg or the world, not when born from a Mudder (color already set).
        if (reason != net.minecraft.world.entity.MobSpawnType.MOB_SUMMONED) {
            setColor(rollColor(level.getRandom()));
        }
        return super.finalizeSpawn(level, difficulty, reason, data, tag);
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) {
        return null; // Blips do not breed this way.
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.AXOLOTL_IDLE_AIR; // placeholder "chirp"
    }

    @Override
    protected SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource source) {
        return SoundEvents.AXOLOTL_HURT; // placeholder "peeeeep"
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.AXOLOTL_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return 1.6F;
    }
}

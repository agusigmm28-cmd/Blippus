package dev.blippus.entity;

import dev.blippus.ModItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * A newborn Blip. Helpless on purpose: it cannot walk or jump, it just sits where it was put,
 * looks around, and chirps when its Mudder is near. Right-click it with an empty hand to pick it
 * up as an item (see HeldBabyBlipItem) and right-click again to put it down.
 *
 * Only what the species notes establish is modelled: no nose, ears or tail, a ~50 cm body,
 * the listed colors with purple rare. Chirps are vanilla placeholder sounds for now.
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

    private static final EntityDataAccessor<Boolean> DATA_CRYING =
            SynchedEntityData.defineId(BabyBlip.class, EntityDataSerializers.BOOLEAN);

    private static final EntityDataAccessor<Boolean> DATA_ASLEEP =
            SynchedEntityData.defineId(BabyBlip.class, EntityDataSerializers.BOOLEAN);

    /** The baby will not fall asleep before this tick (it just woke up, or was just put down). */
    private int nextSleepTick = 100;

    public BabyBlip(EntityType<? extends BabyBlip> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return TamableAnimal.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 10.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.0D); // a newborn cannot walk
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
        // Looking is all a newborn can do. No walking, following or panicking.
        // Asleep babies do not look around.
        this.goalSelector.addGoal(1, new LookAtPlayerGoal(this, Player.class, 6.0F) {
            @Override
            public boolean canUse() {
                return !isAsleep() && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                return !isAsleep() && super.canContinueToUse();
            }
        });
        this.goalSelector.addGoal(2, new RandomLookAroundGoal(this) {
            @Override
            public boolean canUse() {
                return !isAsleep() && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                return !isAsleep() && super.canContinueToUse();
            }
        });
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_COLOR, COLOR_LIGHT_GREEN);
        this.entityData.define(DATA_CRYING, false);
        this.entityData.define(DATA_ASLEEP, false);
    }

    /** True while the Mudder is more than 10 blocks away. Drives the crying face and the peeping. */
    public boolean isCrying() {
        return this.entityData.get(DATA_CRYING);
    }

    /** True while the baby is sleeping. Drives the closed-eyes face and the slumped pose. */
    public boolean isAsleep() {
        return this.entityData.get(DATA_ASLEEP);
    }

    private void setAsleep(boolean asleep) {
        this.entityData.set(DATA_ASLEEP, asleep);
    }

    private void setCrying(boolean crying) {
        this.entityData.set(DATA_CRYING, crying);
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

    // ----- helpless newborn -----

    @Override
    protected float getJumpPower() {
        return 0.0F; // cannot jump
    }

    @Override
    public boolean isPushable() {
        return false; // does not slide around when bumped
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true; // it cannot swim, so do not let it drown where it was left
    }

    // ----- picking up -----

    /** Right-click with an empty hand to hold your Blip. It turns into an item in your hand. */
    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        boolean mine = !isTame() || isOwnedBy(player);
        if (mine && hand == InteractionHand.MAIN_HAND && player.getItemInHand(hand).isEmpty()
                && !player.isSecondaryUseActive()) {
            if (!level().isClientSide) {
                ItemStack held = new ItemStack(ModItems.HELD_BABY_BLIP.get());
                CompoundTag data = new CompoundTag();
                saveWithoutId(data);
                held.addTagElement("Blip", data);
                if (hasCustomName()) {
                    held.setHoverName(getCustomName());
                }
                player.setItemInHand(hand, held);
                playSound(SoundEvents.AXOLOTL_IDLE_AIR, 0.6F, 1.9F);
                if (level() instanceof ServerLevel server) {
                    server.sendParticles(ParticleTypes.HEART, getX(), getY() + 0.5D, getZ(), 4, 0.25D, 0.2D, 0.25D, 0.0D);
                }
                player.displayClientMessage(net.minecraft.network.chat.Component.translatable("msg.blippus.picked_up"), true);
                discard();
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        return super.mobInteract(player, hand);
    }

    // ----- little chirps -----

    @Override
    public void aiStep() {
        super.aiStep();

        if (level().isClientSide) {
            if (isCrying() && tickCount % 6 == 0) {
                // A few falling tears on top of the tear-streaked face.
                level().addParticle(ParticleTypes.FALLING_WATER,
                        getX() + (getRandom().nextDouble() - 0.5D) * 0.25D, getY() + 0.32D,
                        getZ() + (getRandom().nextDouble() - 0.5D) * 0.25D, 0.0D, 0.0D, 0.0D);
            }
            return;
        }

        if (tickCount % 10 == 0) {
            updateCrying();
            updateSleep();
        }

        if (isAsleep() && tickCount % 100 == 0) {
            playSound(SoundEvents.AXOLOTL_IDLE_WATER, 0.15F, 2.0F); // soft sleeping breaths
        }

        if (isCrying()) {
            // "Peep": frightened. Loud enough to hear from a distance, but not shrill.
            if (tickCount % 40 == 0) {
                playSound(SoundEvents.AXOLOTL_HURT, 0.9F, 1.8F + getRandom().nextFloat() * 0.2F);
            }
        } else if (!isAsleep() && tickCount % 120 == 0) {
            LivingEntity owner = getOwner();
            if (owner != null && distanceToSqr(owner) < 9.0D) {
                playSound(SoundEvents.AXOLOTL_IDLE_AIR, 0.5F, 1.9F); // "chirp": happy, mama is here
                if (level() instanceof ServerLevel server) {
                    server.sendParticles(ParticleTypes.HEART, getX(), getY() + 0.5D, getZ(), 1, 0.2D, 0.1D, 0.2D, 0.0D);
                }
            }
        }
    }

    private boolean isNightHere() {
        if (level().dimensionType().hasFixedTime()) return false; // no day or night in the Nether or End
        long time = level().getDayTime() % 24000L;
        return time >= 13000L && time < 23000L;
    }

    /** Falls asleep at night when content. Wakes up at dawn, or if it starts crying. */
    private void updateSleep() {
        boolean night = isNightHere();
        if (isAsleep()) {
            if (!night || isCrying()) {
                setAsleep(false);
            }
        } else if (night && !isCrying() && tickCount >= nextSleepTick) {
            setAsleep(true);
        }
    }

    /** Getting hurt wakes the baby. It drifts back to sleep 10 to 20 seconds later if it is still night. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide) {
            if (isAsleep()) {
                setAsleep(false);
            }
            nextSleepTick = tickCount + 200 + getRandom().nextInt(201);
        }
        return hurt;
    }

    /**
     * Starts crying when its Mudder is more than 10 blocks away (or gone), and calms down once she is
     * back within 8 blocks. The gap stops it flickering at the edge. Babies without an owner never cry.
     */
    private void updateCrying() {
        if (!isTame()) {
            if (isCrying()) setCrying(false);
            return;
        }
        LivingEntity owner = getOwner();
        boolean far = owner == null || distanceToSqr(owner) > 100.0D;
        boolean near = owner != null && distanceToSqr(owner) < 64.0D;
        if (!isCrying() && far) {
            setCrying(true);
        } else if (isCrying() && near) {
            setCrying(false);
        }
    }

    @Override
    public net.minecraft.world.entity.SpawnGroupData finalizeSpawn(net.minecraft.world.level.ServerLevelAccessor level,
            net.minecraft.world.DifficultyInstance difficulty, net.minecraft.world.entity.MobSpawnType reason,
            @Nullable net.minecraft.world.entity.SpawnGroupData data, @Nullable CompoundTag tag) {
        // Eggs and commands get a random color. Births set the color themselves afterwards.
        setColor(rollColor(level.getRandom()));
        return super.finalizeSpawn(level, difficulty, reason, data, tag);
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) {
        return null; // Blips do not breed this way.
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return null; // chirps are handled in aiStep so they only happen near or far from the Mudder
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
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

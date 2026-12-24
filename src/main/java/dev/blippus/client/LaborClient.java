package dev.blippus.client;

import dev.blippus.BellyState;
import dev.blippus.BlippusMod;
import dev.blippus.Network;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** While in labor: no walking, jumping or sneaking, and every click counts as a push instead of its normal action. */
@Mod.EventBusSubscriber(modid = BlippusMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class LaborClient {
    private LaborClient() {}

    @SubscribeEvent
    public static void onMove(MovementInputUpdateEvent event) {
        if (!BellyState.isLabor()) return;
        var input = event.getInput();
        input.forwardImpulse = 0.0F;
        input.leftImpulse = 0.0F;
        input.up = false;
        input.down = false;
        input.left = false;
        input.right = false;
        input.jumping = false;
        input.shiftKeyDown = false;
    }

    @SubscribeEvent
    public static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
        if (!BellyState.isLabor()) return;
        if (event.isAttack() || event.isUseItem()) {
            Network.sendPush();
            event.setCanceled(true);
            event.setSwingHand(false);
        }
    }
}

package de.namechange.mixin;

import de.namechange.NameChangeClient;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Name ueber dem Kopf. */
@Mixin(Player.class)
public class PlayerMixin {
    @Inject(method = "getDisplayName", at = @At("HEAD"), cancellable = true)
    private void namechange$name(CallbackInfoReturnable<Component> cir) {
        Player self = (Player) (Object) this;
        String name = NameChangeClient.NAMES.get(self.getUUID());
        if (name != null && self.level().isClientSide()) cir.setReturnValue(Component.literal(name));
    }
}

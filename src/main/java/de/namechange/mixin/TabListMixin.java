package de.namechange.mixin;

import de.namechange.NameChangeClient;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Name in der Tab-Liste. */
@Mixin(PlayerTabOverlay.class)
public class TabListMixin {
    @Inject(method = "getNameForDisplay", at = @At("HEAD"), cancellable = true)
    private void namechange$tab(PlayerInfo info, CallbackInfoReturnable<Component> cir) {
        String name = NameChangeClient.NAMES.get(info.getProfile().getId());
        if (name != null) cir.setReturnValue(Component.literal(name));
    }
}

package de.namechange.mixin;

import com.mojang.authlib.GameProfile;
import de.namechange.NameChangeClient;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.PlayerSkin;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Skin (Spielfigur, Hand und Tab-Liste). */
@Mixin(PlayerInfo.class)
public class PlayerInfoMixin {
    @Shadow @Final private GameProfile profile;

    @Inject(method = "getSkin", at = @At("HEAD"), cancellable = true)
    private void namechange$skin(CallbackInfoReturnable<PlayerSkin> cir) {
        PlayerSkin skin = NameChangeClient.SKINS.get(profile.getId());
        if (skin != null) cir.setReturnValue(skin);
    }
}

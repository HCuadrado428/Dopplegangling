package io.github.hcuadrado428.dopplegangling.mixin.client;

import com.mojang.authlib.GameProfile;
import io.github.hcuadrado428.dopplegangling.client.cpm.CpmClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Los gestos que hace un impostor se ven en su disfraz, y no en el modelo que tenía antes. */
@Pseudo
@Mixin(targets = "com.tom.cpm.shared.network.packet.ReceiveEventS2C", remap = false)
abstract class CpmEventMixin {
    @ModifyArg(method = "handle", at = @At(value = "INVOKE",
            target = "Lcom/tom/cpm/shared/definition/ModelDefinitionLoader;loadPlayer(Ljava/lang/Object;Ljava/lang/String;)Lcom/tom/cpm/shared/config/Player;"),
            index = 0, require = 0)
    private Object dopplegangling$receiver(Object profile) {
        GameProfile disguise = profile instanceof GameProfile real ? CpmClient.profileFor(real.getId()) : null;
        return disguise == null ? profile : disguise;
    }
}

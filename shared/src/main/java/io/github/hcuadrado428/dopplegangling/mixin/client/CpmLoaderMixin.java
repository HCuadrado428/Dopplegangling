package io.github.hcuadrado428.dopplegangling.mixin.client;

import io.github.hcuadrado428.dopplegangling.client.cpm.CpmClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** CPM guarda a cada impostor aparte del original, para que cada uno haga sus propios gestos. */
@Pseudo
@Mixin(targets = "com.tom.cpm.shared.definition.ModelDefinitionLoader", remap = false)
abstract class CpmLoaderMixin {
    @ModifyVariable(method = "loadPlayer(Ljava/lang/Object;Ljava/lang/String;)Lcom/tom/cpm/shared/config/Player;", at = @At("HEAD"), argsOnly = true, require = 0)
    private String dopplegangling$separate(String name, Object profile) {
        return CpmClient.nameFor(profile, name);
    }
}

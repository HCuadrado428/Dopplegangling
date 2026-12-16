package io.github.hcuadrado428.dopplegangling.mixin;

import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

/** Añade los mixins que dependen de otros mods solo si están instalados. */
public final class MixinPlugin implements IMixinConfigPlugin {
    @Override
    public List<String> getMixins() {
        FabricLoader loader = FabricLoader.getInstance();
        boolean cpm = loader.getEnvironmentType() == EnvType.CLIENT && loader.isModLoaded("cpm");
        return cpm ? List.of("client.CpmProfileMixin", "client.CpmLoaderMixin", "client.CpmEventMixin", "client.CpmPoseMixin", "client.CpmTextureMixin") : null;
    }

    @Override
    public void onLoad(String mixinPackage) {
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String target, String mixin) {
        return true;
    }

    @Override
    public void acceptTargets(Set<String> mine, Set<String> others) {
    }

    @Override
    public void preApply(String target, ClassNode node, String mixin, IMixinInfo info) {
    }

    @Override
    public void postApply(String target, ClassNode node, String mixin, IMixinInfo info) {
    }
}

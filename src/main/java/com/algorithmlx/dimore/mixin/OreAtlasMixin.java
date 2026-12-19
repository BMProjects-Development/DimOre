package com.algorithmlx.dimore.mixin;

import com.algorithmlx.dimore.client.OreSprites;
import net.minecraft.client.renderer.texture.atlas.SpriteSource;
import net.minecraft.client.renderer.texture.atlas.sources.DirectoryLister;
import net.minecraft.server.packs.resources.ResourceManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DirectoryLister.class)
public abstract class OreAtlasMixin {
    @Shadow @Final private String sourcePath;
    @Shadow @Final private String idPrefix;

    @Inject(method = "run", at = @At("TAIL"))
    private void addOres(ResourceManager manager, SpriteSource.Output output, CallbackInfo ci) {
        if ("block".equals(sourcePath) && "block/".equals(idPrefix)) {
            OreSprites.add(manager, output);
        }
    }
}

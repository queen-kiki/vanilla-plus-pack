package dev.vanillaplus.tweaks.mixin.client;

import java.io.InputStream;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.FilePackResources;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.IoSupplier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Leaves out the font of the Allure resource pack, so text uses Minecraft's own. The rest of Allure stays. */
@Mixin(FilePackResources.class)
public abstract class FilePackResourcesMixin {
    @Unique
    private boolean vanillaplus$skip(ResourceLocation file) {
        return file.getNamespace().equals("minecraft")
                && (file.getPath().startsWith("font/") || file.getPath().startsWith("textures/font/"))
                && ((PackResources) this).packId().contains("Allure");
    }

    @Inject(method = "getResource(Lnet/minecraft/server/packs/PackType;Lnet/minecraft/resources/ResourceLocation;)Lnet/minecraft/server/packs/resources/IoSupplier;",
            at = @At("HEAD"), cancellable = true)
    private void vanillaplus$noAllureFont(PackType type, ResourceLocation file, CallbackInfoReturnable<IoSupplier<InputStream>> cir) {
        if (vanillaplus$skip(file)) cir.setReturnValue(null);
    }

    @ModifyVariable(method = "listResources", at = @At("HEAD"), argsOnly = true)
    private PackResources.ResourceOutput vanillaplus$noAllureFontInLists(PackResources.ResourceOutput out) {
        return (file, content) -> {
            if (!vanillaplus$skip(file)) out.accept(file, content);
        };
    }
}

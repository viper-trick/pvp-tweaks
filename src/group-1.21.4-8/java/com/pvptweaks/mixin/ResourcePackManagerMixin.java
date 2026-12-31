package com.pvptweaks.mixin;

import com.pvptweaks.resources.PvpTweaksDynamicPack;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackSelectionConfig;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.repository.RepositorySource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PackRepository.class)
public class ResourcePackManagerMixin {

    @Inject(method = "<init>", at = @At("RETURN"))
    private void pvptweaks$addProvider(RepositorySource[] providers, CallbackInfo ci) {}

    @Inject(method = "discoverAvailable", at = @At("RETURN"), cancellable = true)
    private void pvptweaks$injectDynamicPack(CallbackInfoReturnable<Map<String, Pack>> cir) {
        // Resource packs only: the world's data pack repository uses this class too
        if ((Object) this != Minecraft.getInstance().getResourcePackRepository()) return;

        Map<String, Pack> original = cir.getReturnValue();
        Map<String, Pack> mutable = new LinkedHashMap<>(original);

        PackLocationInfo info = new PackLocationInfo(
                "pvptweaks:dynamic",
                Component.literal("PVP Tweaks Dynamic"),
                PackSource.BUILT_IN,
                Optional.empty());
        PackSelectionConfig pos = new PackSelectionConfig(
                true,
                Pack.Position.TOP, // above the vanilla pack, or its fire models win
                true // fixedPosition
        );
        Pack.ResourcesSupplier factory = new Pack.ResourcesSupplier() {
            @Override
            public PackResources openPrimary(PackLocationInfo info) { return new PvpTweaksDynamicPack(); }

            @Override
            public PackResources openFull(PackLocationInfo info, Pack.Metadata metadata) { return openPrimary(info); }
        };

        Pack profile = Pack.readMetaAndCreate(
                info,
                factory,
                PackType.CLIENT_RESOURCES,
                pos);

        if (profile != null) {
            mutable.put(profile.getId(), profile);
            cir.setReturnValue(Collections.unmodifiableMap(mutable));
        }
    }
}

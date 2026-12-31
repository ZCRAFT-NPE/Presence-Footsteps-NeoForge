package eu.ha3.presencefootsteps.events;

import com.mojang.blaze3d.platform.InputConstants;
import eu.ha3.presencefootsteps.PFConfig;
import eu.ha3.presencefootsteps.PFOptionsScreen;
import eu.ha3.presencefootsteps.PresenceFootsteps;
import eu.ha3.presencefootsteps.sound.SoundEngine;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.event.lifecycle.FMLConstructModEvent;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.AddClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.Lazy;
import org.lwjgl.glfw.GLFW;

import java.nio.file.Path;

public final class NeoForgeEventSubscriber {

    private static final PresenceFootsteps PF = PresenceFootsteps.getInstance();

    public static void init(IEventBus modBus, Dist dist) {
        if (dist != Dist.CLIENT) return;
        modBus.addListener(NeoForgeEventSubscriber::onConstruct);
        modBus.addListener(NeoForgeEventSubscriber::registerKeyBinding);
        NeoForge.EVENT_BUS.addListener(NeoForgeEventSubscriber::onAddClientReloadListeners);
        NeoForge.EVENT_BUS.addListener(NeoForgeEventSubscriber::onClientTick);
    }

    private static void onConstruct(final FMLConstructModEvent event) {
        PresenceFootsteps.logger.info("Presence Footsteps starting");
        ModList.get().getModContainerById(PresenceFootsteps.MOD_ID).orElseThrow()
                .registerExtensionPoint(IConfigScreenFactory.class, (container, parent) -> new PFOptionsScreen(parent));
    }

    private static void onAddClientReloadListeners(final AddClientReloadListenersEvent event) {
        final Path pfFolder = FMLPaths.CONFIGDIR.get().resolve(PresenceFootsteps.MOD_ID);
        PF.config = new PFConfig(pfFolder.resolve("userconfig.json"), PF);
        PF.config.load();
        PF.engine = new SoundEngine(PF.config);
        event.addListener(Identifier.fromNamespaceAndPath(PresenceFootsteps.MOD_ID, "sound_engine"), PF.engine);
    }

    private static void registerKeyBinding(final RegisterKeyMappingsEvent event) {
        PF.keyBinding = Lazy.of(() ->
                new KeyMapping("key.presencefootsteps.settings",
                        InputConstants.Type.KEYSYM,
                        GLFW.GLFW_KEY_F10,
                        KeyMapping.Category.MISC));
        event.register(PF.keyBinding.get());
    }

    private static void onClientTick(final ClientTickEvent.Post event) {
        var mc = net.minecraft.client.Minecraft.getInstance();
        if (PF.keyBinding != null && PF.config != null) {
            while (PF.keyBinding.get().consumeClick()) {
                if (mc.screen == null) {
                    mc.setScreen(new PFOptionsScreen(null));
                }
            }
        }
        if (mc.player != null && !mc.player.isRemoved()) {
            PF.engine.onFrame(mc, mc.player);
        }
    }
}

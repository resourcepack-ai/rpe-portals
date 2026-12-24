package ai.resourcepack.addons.portals;

import ai.resourcepack.addons.portals.api.PortalsApi;
import ai.resourcepack.addons.portals.platform.Platform;
import ai.resourcepack.addons.portals.platform.Ticks;
import ai.resourcepack.addons.portals.command.PortalsCommand;
import ai.resourcepack.addons.portals.config.Settings;
import ai.resourcepack.addons.portals.portal.PortalClicks;
import ai.resourcepack.addons.portals.portal.Portals;
import ai.resourcepack.addons.portals.text.Words;
import ai.resourcepack.addons.portals.place.Placer;
import ai.resourcepack.addons.portals.travel.Crossings;
import ai.resourcepack.addons.portals.window.BlockLooks;
import ai.resourcepack.addons.portals.window.ClientAssets;
import ai.resourcepack.addons.portals.window.MapColours;
import ai.resourcepack.addons.portals.window.WindowMaps;
import ai.resourcepack.addons.portals.window.WindowShader;
import ai.resourcepack.engine.RPEnginePlugin;
import ai.resourcepack.engine.api.AddonContent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Objects;


/**
 * Portals: rings of sparks that open onto somewhere else. Mark a place,
 * open a portal in front of you, see the other place through it, walk through.
 *
 * <p>The ring is a 3D shader object RP Engine draws; this plugin decides where
 * the two of a pair stand, writes the far side into maps that the pack's text
 * shader draws in the hole ({@link WindowMaps}) and carries players across
 * ({@link Crossings}).
 */
public final class PortalsPlugin extends JavaPlugin implements Listener {

    private static final String NS = "portals";

    private Settings settings;
    private Portals portals;
    private WindowMaps windows;
    private Crossings crossings;
    private Placer placer;

    /** The Minecraft the window's shaders are written for (WindowShader's pack format). */
    private static final String GAME = "26.2";

    @Override
    public void onEnable() {
        Words.load(this);
        if (!(getServer().getPluginManager().getPlugin("RPEngine") instanceof RPEnginePlugin engine) || !engine.isEnabled()) {
            getLogger().severe(Words.console("engine-missing"));
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        String game = getServer().getBukkitVersion().split("-|\\.build")[0];
        if (!game.equals(GAME) && !game.startsWith(GAME + ".")) {
            // Any other game has shaders these replace nothing in, and shows a window's data as a box of noise.
            getLogger().severe(Words.console("wrong-version", "wanted", GAME, "version", game));
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        ai.resourcepack.common.banner.StartupBanner banner = ai.resourcepack.common.banner.StartupBanner.begin(this)
                .name("Portals")
                .addonOf("RP Engine")
                .tagline(Words.console("tagline"))
                .docs("https://resourcepack.ai/docs/rp-engine/portals");
        saveDefaultConfig();
        settings = Settings.read(getConfig());
        MapColours colours = new MapColours();
        try {
            boolean changed = AddonContent.install(this, engine, NS);
            // The window shaders carry this server's map colour table.
            changed |= WindowShader.write(engine.getDataFolder().toPath().resolve("content").resolve(NS), colours);
            if (changed) {
                engine.reload();
            }
        } catch (Exception e) {
            getLogger().severe(Words.console("content-not-installed", "error", e.getMessage()));
        }
        if (!engine.shaderObjects().supported()) {
            getLogger().warning(Words.console("no-shader-objects"));
        }
        portals = new Portals(this, engine.shaderObjects(), settings);
        ClientAssets assets = new ClientAssets();
        BlockLooks looks = new BlockLooks(assets);
        windows = new WindowMaps(this, colours, looks);
        windows.sweep();
        portals.windows(windows);
        // Real block textures, once the game's own files are to hand.
        assets.load(this, getConfig().getBoolean("textures.download", true), () -> {
            looks.reset();
            windows.redrawAll();
        });
        crossings = new Crossings(portals);
        placer = new Placer(this, portals, settings);
        getServer().getPluginManager().registerEvents(this, this);
        getServer().getPluginManager().registerEvents(portals, this);
        // Rings an older version saved with the world, before any pair exists.
        getServer().getScheduler().runTask(this, () -> {
            int stray = portals.sweep();
            if (stray > 0) getLogger().info(Words.console("stray-rings", "count", stray));
        });
        getServer().getPluginManager().registerEvents(crossings, this);
        getServer().getPluginManager().registerEvents(new PortalClicks(portals, windows), this);
        PortalsCommand command = new PortalsCommand(this);
        Objects.requireNonNull(getCommand("portals")).setExecutor(command);
        Objects.requireNonNull(getCommand("portals")).setTabCompleter(command);
        getServer().getScheduler().runTaskTimer(this, () -> {
            Ticks.advance();
            Platform.tick();
            portals.tick();
            windows.tick();
        }, 1L, 1L);
        getServer().getServicesManager().register(PortalsApi.class, new PortalsService(this), this, ServicePriority.Normal);
        banner.ok("Commands", Words.console("commands"));
        banner.print();
    }

    @Override
    public void onDisable() {
        getServer().getServicesManager().unregisterAll(this);
        if (portals != null) portals.closeAllNow();
        if (windows != null) windows.closeAll();
    }

    public void reloadSettings() {
        Words.load(this);
        reloadConfig();
        settings = Settings.read(getConfig());
        portals.settings(settings);
        placer.settings(settings);
    }

    public Settings settings() {
        return settings;
    }

    public WindowMaps windows() {
        return windows;
    }

    public Portals portals() {
        return portals;
    }

    public Placer placer() {
        return placer;
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        crossings.forget(event.getPlayer().getUniqueId());
    }
}

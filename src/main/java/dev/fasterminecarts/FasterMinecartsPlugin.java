package dev.fasterminecarts;

import dev.fasterminecarts.cart.BlockModifierService;
import dev.fasterminecarts.cart.CartPhysicsEngine;
import dev.fasterminecarts.cart.MinecartListener;
import dev.fasterminecarts.cart.MinecartRegistry;
import dev.fasterminecarts.cart.MinecartTicker;
import dev.fasterminecarts.command.FasterMinecartsCommand;
import dev.fasterminecarts.command.InfoPrinter;
import dev.fasterminecarts.config.ConfigManager;
import dev.fasterminecarts.effect.EffectService;
import dev.fasterminecarts.message.MessageService;
import dev.fasterminecarts.rail.RailLookahead;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

public final class FasterMinecartsPlugin extends JavaPlugin {

    private MinecartTicker ticker;

    @Override
    public void onEnable() {
        ConfigManager configManager = new ConfigManager(this);
        configManager.load();

        MessageService messageService = new MessageService(configManager);
        MinecartRegistry registry = new MinecartRegistry();
        CartPhysicsEngine engine = new CartPhysicsEngine(
                configManager,
                new BlockModifierService(),
                new RailLookahead(),
                new EffectService());
        ticker = new MinecartTicker(this, registry, engine);

        if (!registerCommand(configManager, messageService)) {
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        getServer().getPluginManager().registerEvents(new MinecartListener(registry), this);
        registry.scanLoadedWorlds();
        ticker.start();
    }

    @Override
    public void onDisable() {
        if (ticker != null) {
            ticker.shutdown();
            ticker = null;
        }
    }

    private boolean registerCommand(ConfigManager configManager, MessageService messageService) {
        PluginCommand command = getCommand("fasterminecarts");
        if (command == null) {
            getLogger().severe("The fasterminecarts command is missing from plugin.yml.");
            return false;
        }
        FasterMinecartsCommand handler = new FasterMinecartsCommand(
                configManager,
                messageService,
                new InfoPrinter(configManager, messageService));
        command.setExecutor(handler);
        command.setTabCompleter(handler);
        return true;
    }
}

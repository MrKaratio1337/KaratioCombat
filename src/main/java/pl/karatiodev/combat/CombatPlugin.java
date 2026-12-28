package pl.karatiodev.combat;

import dev.rollczi.litecommands.LiteCommands;
import dev.rollczi.litecommands.bukkit.LiteBukkitFactory;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;
import pl.karatiodev.combat.commands.KaratioCombatCommand;
import pl.karatiodev.combat.config.ConfigFactory;
import pl.karatiodev.combat.config.PluginConfig;
import pl.karatiodev.combat.listeners.CombatListener;
import pl.karatiodev.combat.listeners.DeathChestListener;
import pl.karatiodev.combat.listeners.RegionListener;
import pl.karatiodev.combat.listeners.UpdateListener;
import pl.karatiodev.combat.services.CombatService;
import pl.karatiodev.combat.services.DeathChestService;
import pl.karatiodev.combat.services.MessageService;
import pl.karatiodev.combat.services.RegionService;
import pl.karatiodev.combat.utilities.ChatUtility;

@Getter
public class CombatPlugin extends JavaPlugin {

    private LiteCommands<?> liteCommands;

    private PluginConfig pluginConfig;
    private MessageService messageService;
    private CombatService combatService;
    private UpdateChecker updateChecker;
    private RegionService regionService;
    private DeathChestService deathChestService;

    private boolean regionSupport;

    @Override
    public void onEnable() {
        this.pluginConfig = ConfigFactory.load(this);

        this.messageService = new MessageService(this);
        this.combatService = new CombatService(this);
        this.updateChecker = new UpdateChecker(this);
        this.regionService = new RegionService(this);
        this.deathChestService = new DeathChestService(this);

        updateChecker.checkForUpdates();

        PluginManager pluginManager = getServer().getPluginManager();

        this.regionSupport = pluginManager.isPluginEnabled("WorldGuard") && pluginManager.isPluginEnabled("WorldEdit");
        if(!this.regionSupport) getLogger().warning("WorldGuard or WorldEdit not found. Region support disabled.");

        this.registerListeners();

        this.liteCommands = LiteBukkitFactory.builder(this)
                .commands(new KaratioCombatCommand(this))
                .invalidUsage((invocation, result, chain) -> {
                    CommandSender sender = invocation.sender();
                    sender.sendMessage(ChatUtility.parse(this.pluginConfig.getMessages().getInvalidUsage()));
                })
                .missingPermission((invocation, result, chain) -> {
                    CommandSender sender = invocation.sender();
                    sender.sendMessage(ChatUtility.parse(this.pluginConfig.getMessages().getNoPermission()));
                })
                .build();
    }

    @Override
    public void onDisable() {
        if(this.combatService != null) this.combatService.clearAllCombats();
        if(this.liteCommands != null) this.liteCommands.unregister();
        if(this.deathChestService != null) this.deathChestService.stop();
    }

    private void registerListeners(){
        PluginManager pluginManager = Bukkit.getPluginManager();

        pluginManager.registerEvents(new CombatListener(this), this);
        pluginManager.registerEvents(new UpdateListener(this), this);
        pluginManager.registerEvents(new DeathChestListener(this), this);

        if(this.regionSupport){
            pluginManager.registerEvents(new RegionListener(this), this);
        }
    }
}

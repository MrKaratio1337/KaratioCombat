package pl.karatiodev.combat.listeners;

import lombok.RequiredArgsConstructor;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import pl.karatiodev.combat.CombatPlugin;
import pl.karatiodev.combat.utilities.ChatUtility;

import java.util.Collection;
import java.util.UUID;

@RequiredArgsConstructor
public class DeathChestListener implements Listener {

    private final CombatPlugin plugin;

    @EventHandler(priority = EventPriority.HIGH)
    public void onDeath(PlayerDeathEvent event){
        Player player = event.getEntity();

        if(!plugin.getPluginConfig().getAntylogout().getDeathChest().isEnabled()) return;

        Collection<ItemStack> drops = event.getDrops();
        if(drops.isEmpty() || drops.size() > 54) return;

        ItemStack[] contents = drops.toArray(new ItemStack[0]);
        if(plugin.getDeathChestService().createChestData(player, player.getLocation(), contents)) drops.clear();

        plugin.getDeathChestService().createChestData(player, player.getLocation(), contents);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event){
        if(event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        Block block = event.getClickedBlock();
        if(block == null || !plugin.getDeathChestService().isDeathChest(block)) return;

        event.setCancelled(true);

        Player player = event.getPlayer();
        UUID ownerUuid = plugin.getDeathChestService().getOwnerUuid(block);
        boolean expired = plugin.getDeathChestService().isExpired(block);
        boolean allowEveryone = plugin.getPluginConfig().getAntylogout().getDeathChest().isEveryCanLootAfterExpire();

        boolean isOwner = ownerUuid != null && ownerUuid.equals(player.getUniqueId());

        if(!isOwner){
            if(!expired){
                long seconds = plugin.getDeathChestService().getRemainingSeconds(block);
                long remainingMins = Math.max(1L, (seconds + 59L) / 60L);
                player.sendMessage(ChatUtility.parse(plugin.getPluginConfig().getMessages().getDeathChestNotOwner().replace("%time%", remainingMins + "m")));
                return;
            } else {
                if(!allowEveryone){
                    player.sendMessage(ChatUtility.parse(plugin.getPluginConfig().getMessages().getDeathChestNotOwner()));
                    return;
                }
            }
        }

        plugin.getDeathChestService().openDeathChestGui(player, block);
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event){
        Inventory inventory = event.getInventory();

        if(!plugin.getDeathChestService().getOpenDeathChests().containsKey(inventory)) return;
        if(!plugin.isEnabled()) return;

        plugin.getServer().getScheduler().runTask(plugin, () -> {
            if(!inventory.getViewers().isEmpty()) return;

            plugin.getDeathChestService().saveChestFromGui(inventory);
        });
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event){
        Block block = event.getBlock();
        if(!plugin.getDeathChestService().isDeathChest(block)) return;
        if(plugin.getDeathChestService().isChestOpen(block)){
            event.setCancelled(true);
            return;
        }

        Player player = event.getPlayer();
        UUID ownerUuid = plugin.getDeathChestService().getOwnerUuid(block);
        boolean expired = plugin.getDeathChestService().isExpired(block);
        boolean isOwner = ownerUuid != null && ownerUuid.equals(player.getUniqueId());

        if(!isOwner && !expired){
            event.setCancelled(true);
            player.sendMessage(ChatUtility.parse(plugin.getPluginConfig().getMessages().getDeathChestNotOwner()));
        } else {
            plugin.getDeathChestService().removeChest(block.getLocation());
        }
    }
}

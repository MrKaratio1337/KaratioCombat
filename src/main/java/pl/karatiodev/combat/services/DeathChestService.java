package pl.karatiodev.combat.services;

import lombok.Getter;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.block.Chest;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitTask;
import pl.karatiodev.combat.CombatPlugin;
import pl.karatiodev.combat.utilities.ChatUtility;
import pl.karatiodev.combat.utilities.ItemSerializeUtility;

import java.util.ArrayList;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class DeathChestService {

    private final CombatPlugin plugin;
    private final NamespacedKey itemsKey;
    private final NamespacedKey ownerUuidKey;
    private final NamespacedKey ownerNameKey;
    private final NamespacedKey expireKey;

    @Getter
    private final Map<Inventory, Location> openDeathChests = new ConcurrentHashMap<>();
    private final Map<Location, Inventory> activeInventories = new ConcurrentHashMap<>();

    @Getter
    private final Map<Location, TextDisplayData> activeDisplays = new ConcurrentHashMap<>();

    private BukkitTask cleanupTask;

    public DeathChestService(CombatPlugin plugin){
        this.plugin = plugin;
        this.itemsKey = new NamespacedKey(plugin, "death_chest_items");
        this.ownerUuidKey = new NamespacedKey(plugin, "death_chest_owner_uuid");
        this.ownerNameKey = new NamespacedKey(plugin, "death_chest_owner_name");
        this.expireKey = new NamespacedKey(plugin, "death_chest_expire");
        startCleanupTask();
    }

    public boolean createChestData(Player player, Location location, ItemStack[] contents){
        Block block = location.getBlock();
        String serializedItems = ItemSerializeUtility.itemStackArrayToBase64(contents);

        if(!block.getType().isAir()) return false;
        block.setType(Material.CHEST);

        if(block.getState() instanceof Chest chest){
            PersistentDataContainer pdc = chest.getPersistentDataContainer();

            pdc.set(itemsKey, PersistentDataType.STRING, serializedItems);
            pdc.set(ownerUuidKey, PersistentDataType.STRING, player.getUniqueId().toString());
            pdc.set(ownerNameKey, PersistentDataType.STRING, player.getName());

            int expireMinutes = plugin.getPluginConfig().getAntylogout().getDeathChest().getExpireTimeMinutes();
            long expireTimeMillis = System.currentTimeMillis() + (expireMinutes * 60L * 1000L);
            pdc.set(expireKey, PersistentDataType.LONG, expireTimeMillis);

            if(!chest.update()) return false;

            Location displayLoc = block.getLocation().clone().add(0.5, 1.2, 0.5);
            TextDisplay textDisplay = player.getWorld().spawn(displayLoc, TextDisplay.class, display -> {
                display.text(Component.text(formatTime(expireTimeMillis - System.currentTimeMillis())));
                display.setBillboard(org.bukkit.entity.Display.Billboard.CENTER);
                display.setShadowed(true);
            });

            activeDisplays.put(block.getLocation(), new TextDisplayData(textDisplay, expireTimeMillis));

            player.sendMessage(ChatUtility.parse(plugin.getPluginConfig().getMessages().getDeathChestSpawned().replace("%time%", String.valueOf(expireMinutes))));
            return true;
        }

        return true;
    }

    public void openDeathChestGui(Player player, Block block){
        if(!(block.getState() instanceof Chest chest)) return;
        PersistentDataContainer pdc = chest.getPersistentDataContainer();

        if(!pdc.has(itemsKey, PersistentDataType.STRING)) return;

        Location location = block.getLocation();
        Inventory existingInventory = activeInventories.get(location);

        if(existingInventory != null){
            player.openInventory(existingInventory);
            return;
        }

        String ownerName = pdc.get(ownerNameKey, PersistentDataType.STRING);
        Inventory gui = Bukkit.createInventory(null, 54, ChatUtility.parse("<dark_red>Chest: <yellow>" + ownerName));

        String serializedItems = pdc.get(itemsKey, PersistentDataType.STRING);
        ItemStack[] items = ItemSerializeUtility.itemStackArrayFromBase64(serializedItems);
        gui.setContents(items);

        openDeathChests.put(gui, location);
        activeInventories.put(location, gui);

        player.openInventory(gui);
    }

    public void saveChestFromGui(Inventory inventory) {
        Location loc = openDeathChests.get(inventory);
        if (loc == null) return;

        Block block = loc.getBlock();
        if(!isDeathChest(block)){
            openDeathChests.remove(inventory);
            activeInventories.remove(loc, inventory);
            return;
        }

        if (block.getState() instanceof Chest chest) {
            PersistentDataContainer pdc = chest.getPersistentDataContainer();

            ItemStack[] contents = inventory.getContents();

            boolean isEmpty = true;
            for (ItemStack item : contents) {
                if (item != null && item.getType() != Material.AIR) {
                    isEmpty = false;
                    break;
                }
            }

            if (isEmpty) {
                removeChest(loc);
            } else {
                String serializedItems = ItemSerializeUtility.itemStackArrayToBase64(contents);
                pdc.set(itemsKey, PersistentDataType.STRING, serializedItems);
                if(!chest.update()){
                    plugin.getLogger().warning("Failed to save DeathChest at " + loc);
                    return;
                }
            }
            openDeathChests.remove(inventory);
            activeInventories.remove(loc, inventory);
        }
    }

    public void removeChest(Location location){
        if (location == null) return;
        Location chestLoc = location.getBlock().getLocation();

        TextDisplayData displayData = activeDisplays.remove(chestLoc);
        if (displayData != null && displayData.getDisplay().isValid()) {
            displayData.getDisplay().remove();
        }

        Block block = chestLoc.getBlock();
        if(block.getType() == Material.CHEST){
            block.setType(Material.AIR);
        }
    }

    public boolean isDeathChest(Block block) {
        if (block == null || block.getType() != Material.CHEST) return false;
        if (block.getState() instanceof Chest chest) {
            return chest.getPersistentDataContainer().has(itemsKey, PersistentDataType.STRING);
        }
        return false;
    }

    public UUID getOwnerUuid(Block block) {
        if (!(block.getState() instanceof Chest chest)) return null;
        String uuidStr = chest.getPersistentDataContainer().get(ownerUuidKey, PersistentDataType.STRING);
        return uuidStr != null ? UUID.fromString(uuidStr) : null;
    }

    public boolean isExpired(Block block) {
        if (!(block.getState() instanceof Chest chest)) return true;
        Long expireTime = chest.getPersistentDataContainer().get(expireKey, PersistentDataType.LONG);
        if (expireTime == null) return true;
        return System.currentTimeMillis() >= expireTime;
    }

    public long getRemainingSeconds(Block block) {
        if (!(block.getState() instanceof Chest chest)) return 0;
        Long expireTime = chest.getPersistentDataContainer().get(expireKey, PersistentDataType.LONG);
        if (expireTime == null) return 0;
        long diff = expireTime - System.currentTimeMillis();
        return Math.max(0, diff / 1000L);
    }

    private String formatTime(long millis) {
        long totalSeconds = Math.max(0, millis / 1000L);
        long minutes = totalSeconds / 60;
        long seconds = totalSeconds % 60;
        return String.format("<red>%02d:%02d", minutes, seconds);
    }

    private void startCleanupTask(){
        this.cleanupTask = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            long now = System.currentTimeMillis();

            activeDisplays.forEach((loc, data) -> {
                TextDisplay display = data.getDisplay();
                if (display == null || !display.isValid()) {
                    activeDisplays.remove(loc);
                    return;
                }

                long remaining = data.getExpireTimeMillis() - now;
                if (remaining <= 0) {
                    display.remove();
                    activeDisplays.remove(loc);
                } else {
                    display.text(ChatUtility.parse(formatTime(remaining)));
                }
            });
        }, 0L, 20L);
    }

    public boolean isChestOpen(Block block){
        return activeInventories.containsKey(block.getLocation());
    }

    public void stop(){
        if(cleanupTask != null) cleanupTask.cancel();
        activeDisplays.values().forEach(data -> {
            if (data.getDisplay().isValid()) {
                data.getDisplay().remove();
            }
        });
        activeDisplays.clear();

        for(Inventory inventory : new ArrayList<>(openDeathChests.keySet())){
            for(HumanEntity viewer : new ArrayList<>(inventory.getViewers())){
                viewer.closeInventory();
            }

            saveChestFromGui(inventory);
        }

        openDeathChests.clear();
        activeInventories.clear();
    }

    public static class TextDisplayData {
        private final TextDisplay display;
        private final long expireTimeMillis;

        public TextDisplayData(TextDisplay display, long expireTimeMillis) {
            this.display = display;
            this.expireTimeMillis = expireTimeMillis;
        }

        public TextDisplay getDisplay() {
            return display;
        }

        public long getExpireTimeMillis() {
            return expireTimeMillis;
        }
    }
}

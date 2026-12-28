package pl.karatiodev.combat.config;

import eu.okaeri.configs.OkaeriConfig;
import eu.okaeri.configs.annotation.Comment;
import eu.okaeri.configs.annotation.CustomKey;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class PluginConfig extends OkaeriConfig {

    @Comment("Combat Settings")
    private Antylogout antylogout = new Antylogout();

    @Comment("Messages Settings")
    private Messages messages = new Messages();

    @Getter
    @Setter
    public static class Antylogout extends OkaeriConfig {
        private int time = 30;
        private List<String> start = List.of(
                "<red>You are in combat! Do not log out for <seconds>s.",
                "[ACTIONBAR] <red>Combat: <yellow><seconds>s",
                "[BOSSBAR] <red>Combat: <yellow><seconds>s"
        );
        
        private List<String> end = List.of(
                "<green>You have finished fighting. You can safely log out.\"",
                "[ACTIONBAR] Combat ended!"
        );

        private Settings settings = new Settings();
        private Commands commands = new Commands();
        private Regions regions = new Regions();
        private DeathChest deathChest = new DeathChest();
    }

    @Getter
    @Setter
    public static class Settings extends OkaeriConfig{
        private boolean mobs = false;
        private boolean projectile = true;
        private boolean pearl = false;

        @CustomKey("bossbar-timer")
        private boolean bossbarTimer = false;

        private boolean enderchest = false;

        @CustomKey("block-portals")
        private boolean blockPortals = false;
    }

    @Getter
    @Setter
    public static class Commands extends OkaeriConfig {
        private List<String> whitelist = List.of("msg", "r", "helpop");
    }

    @Getter
    @Setter
    public static class Regions extends OkaeriConfig {
        private List<String> blocked = List.of("spawn");
    }

    @Getter
    @Setter
    public static class Messages extends OkaeriConfig {
        @CustomKey("logouyt-during-fight")
        private String logoutDuringFight = "<red>Player <yellow><player></yellow> logged out during combat!";

        @CustomKey("cannot-enter-region")
        private String cannotEnterRegion = "<red>You cannot enter this region during combat!";

        @CustomKey("cannot-use-command")
        private String cannotUseCommand = "<red>You cannot use this command during combat!";

        @CustomKey("invalid-usage")
        private String invalidUsage = "<red>Correct usage: /karatiocombat [reload]";

        @CustomKey("no-permission")
        private String noPermission = "<red>You do not have permission to that command!";

        @CustomKey("config-reloaded")
        private String configReloaded = "<green>Configuration reloaded!";

        @CustomKey("cannot-open-enderchest")
        private String cannotOpenEnderchest = "<red>You cannot open an Ender Chest during combat!";

        @CustomKey("death-chest-spawned")
        private String deathChestSpawned = "<green>Your items were left behind in a chest at the place of your death! You have <yellow>%time% minutes</yellow> to take them.";

        @CustomKey("death-chest-looted")
        private String deathChestLooted = "<green>You have retrieved your items from the death chest!";

        @CustomKey("death-chest-not-owner")
        private String deathChestNotOwner = "<red>This chest does not belong to you! The other players can open it in <yellow>%time%</yellow>.";

        @CustomKey("death-chest-expired")
        private String deathChestExpired = "<yellow>The chest's protection period has expired. Anyone can loot it now!";

        @CustomKey("cannot-use-portal")
        private String cannotUsePortal = "<red>You cannot use portals during combat!";
    }

    @Getter
    @Setter
    public static class DeathChest extends OkaeriConfig {
        @CustomKey("enabled")
        private boolean enabled = true;

        @CustomKey("expire-time-minutes")
        private int expireTimeMinutes = 5;

        @CustomKey("everyone-can-loot-after-expire")
        private boolean everyCanLootAfterExpire = true;
    }
}

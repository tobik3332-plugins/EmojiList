package cz.emojilist;

import cz.emojilist.command.EmojiCommand;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import org.bukkit.plugin.java.JavaPlugin;

public final class EmojiListPlugin extends JavaPlugin {

    private boolean nexoAvailable;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        this.nexoAvailable = getServer().getPluginManager().getPlugin("Nexo") != null;

        this.getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, commands ->
                commands.registrar().register(
                        "emojis",
                        "Otevře knížkové GUI se seznamem emoji",
                        new EmojiCommand(this)
                )
        );

        getLogger().info("EmojiList zapnut (Nexo: " + (nexoAvailable ? "nalezeno" : "nenalezeno") + ").");
    }

    @Override
    public void reloadConfig() {
        super.reloadConfig();
        this.nexoAvailable = getServer().getPluginManager().getPlugin("Nexo") != null;
    }

    public boolean isNexoAvailable() {
        return nexoAvailable;
    }
}

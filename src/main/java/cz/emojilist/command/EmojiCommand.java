package cz.emojilist.command;

import cz.emojilist.EmojiListPlugin;
import cz.emojilist.util.TextFormatter;
import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import net.kyori.adventure.inventory.Book;
import net.kyori.adventure.text.Component;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public class EmojiCommand implements BasicCommand {

    private final EmojiListPlugin plugin;

    public EmojiCommand(EmojiListPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public void execute(CommandSourceStack sourceStack, String[] args) {
        CommandSender sender = sourceStack.getSender();

        if (args.length > 0 && args[0].equalsIgnoreCase("reload")) {
            if (!sender.hasPermission("emojilist.reload")) {
                sender.sendMessage(parseMessage("messages.no-permission", "&cNa tento příkaz nemáš dostatečná oprávnění!"));
                return;
            }
            plugin.reloadConfig();
            sender.sendMessage(parseMessage("messages.reload-success", "&aKonfigurace pluginu EmojiList byla úspěšně načtena."));
            return;
        }

        if (!(sender instanceof Player player)) {
            sender.sendMessage(parseMessage("messages.only-players", "&cTento příkaz může použít pouze hráč ve hře."));
            return;
        }

        if (!player.hasPermission("emojilist.list")) {
            player.sendMessage(parseMessage("messages.no-permission", "&cNa tento příkaz nemáš dostatečná oprávnění!"));
            return;
        }

        Book book = buildBook();
        player.openBook(book);
    }

    @Override
    public List<String> suggest(CommandSourceStack sourceStack, String[] args) {
        if (args.length == 1 && sourceStack.getSender().hasPermission("emojilist.reload")) {
            String prefix = args[0].toLowerCase(Locale.ROOT);
            if ("reload".startsWith(prefix)) {
                return List.of("reload");
            }
        }
        return List.of();
    }

    private Book buildBook() {
        boolean nexoAvailable = plugin.isNexoAvailable();

        String rawTitle = plugin.getConfig().getString("book.title", "&6EmojiList");
        String rawAuthor = plugin.getConfig().getString("book.author", "&7Server");

        Component title = TextFormatter.parse(rawTitle, nexoAvailable);
        Component author = TextFormatter.parse(rawAuthor, nexoAvailable);

        List<Component> pages = new ArrayList<>();
        ConfigurationSection guiSection = plugin.getConfig().getConfigurationSection("book-gui");

        if (guiSection != null) {
            List<String> keys = new ArrayList<>(guiSection.getKeys(false));
            keys.sort(Comparator.comparingInt(EmojiCommand::extractPageNumber)
                    .thenComparing(Comparator.naturalOrder()));

            for (String key : keys) {
                List<String> lines = guiSection.getStringList(key);
                Component pageComponent = Component.empty();
                for (int i = 0; i < lines.size(); i++) {
                    Component lineComp = TextFormatter.parse(lines.get(i), nexoAvailable);
                    pageComponent = pageComponent.append(lineComp);
                    if (i < lines.size() - 1) {
                        pageComponent = pageComponent.append(Component.newline());
                    }
                }
                pages.add(pageComponent);
            }
        }

        if (pages.isEmpty()) {
            pages.add(Component.text("Prázdný seznam emoji."));
        }

        return Book.book(title, author, pages);
    }

    private Component parseMessage(String path, String fallback) {
        String raw = plugin.getConfig().getString(path, fallback);
        return TextFormatter.parse(raw, plugin.isNexoAvailable());
    }

    private static int extractPageNumber(String key) {
        String digits = key.replaceAll("\\D+", "");
        if (digits.isEmpty()) {
            return Integer.MAX_VALUE;
        }
        try {
            return Integer.parseInt(digits);
        } catch (NumberFormatException e) {
            return Integer.MAX_VALUE;
        }
    }
}

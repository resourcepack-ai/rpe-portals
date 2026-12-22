package ai.resourcepack.addons.portals.text;

import ai.resourcepack.common.text.Messages;
import ai.resourcepack.common.text.MessagesFile;
import org.bukkit.plugin.Plugin;

import java.util.Map;
import java.util.function.UnaryOperator;

/**
 * Everything the plugin says, out of {@code messages.yml}. The words are in
 * that file and nowhere in the code; a line the server's copy does not have is
 * the English one from the jar.
 */
public final class Words {

    /** Where the words were before they had a file of their own. */
    private static final Map<String, String> MOVED = Map.of("messages", "players");

    private Words() {
    }

    /** Reads the server's messages.yml. Before config.yml, which older versions kept the words in. */
    public static void load(Plugin plugin) {
        Messages.format(UnaryOperator.identity(), Text.MM::escapeTags);
        MessagesFile.load(plugin.getDataFolder().toPath(), MOVED, plugin.getLogger()::warning);
    }

    /** What a player is told, as MiniMessage. A value in it is never read as markup. */
    public static String player(String key, Object... values) {
        return Messages.get("players." + key, values);
    }

    /** A line for the console. */
    public static String console(String key, Object... values) {
        return Messages.get("console." + key, values);
    }
}

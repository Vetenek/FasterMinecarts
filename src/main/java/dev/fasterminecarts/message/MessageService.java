package dev.fasterminecarts.message;

import dev.fasterminecarts.config.ConfigManager;
import dev.fasterminecarts.config.PluginSettings.MessageFormat;
import dev.fasterminecarts.config.PluginSettings.MessageSettings;
import org.bukkit.command.CommandSender;

public final class MessageService {

    private final ConfigManager configManager;
    private final MessageRenderer legacyRenderer = new LegacyRenderer();
    private final MessageRenderer miniMessageRenderer;

    public MessageService(ConfigManager configManager) {
        this.configManager = configManager;
        this.miniMessageRenderer = createMiniMessageRenderer();
    }

    public void send(CommandSender sender, String key, String... placeholders) {
        deliver(sender, true, key, placeholders);
    }

    public void sendPlain(CommandSender sender, String key, String... placeholders) {
        deliver(sender, false, key, placeholders);
    }

    public String template(String key) {
        return configManager.settings().messages().template(key);
    }

    private void deliver(CommandSender sender, boolean withPrefix, String key, String[] placeholders) {
        MessageSettings messages = configManager.settings().messages();
        String body = applyPlaceholders(messages.template(key), placeholders);
        if (body.isEmpty()) {
            return;
        }
        String text = withPrefix ? messages.prefix() + body : body;
        selectRenderer(messages.format()).send(sender, text);
    }

    private MessageRenderer selectRenderer(MessageFormat format) {
        if (format == MessageFormat.LEGACY || miniMessageRenderer == null) {
            return legacyRenderer;
        }
        return miniMessageRenderer;
    }

    private String applyPlaceholders(String template, String[] placeholders) {
        String result = template;
        for (int index = 0; index + 1 < placeholders.length; index += 2) {
            result = result.replace("{" + placeholders[index] + "}", placeholders[index + 1]);
        }
        return result;
    }

    private static MessageRenderer createMiniMessageRenderer() {
        try {
            Class.forName("net.kyori.adventure.text.minimessage.MiniMessage");
            return new MiniMessageRenderer();
        } catch (ClassNotFoundException | LinkageError exception) {
            return null;
        }
    }
}

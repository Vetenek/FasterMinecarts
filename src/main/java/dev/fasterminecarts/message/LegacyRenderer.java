package dev.fasterminecarts.message;

import net.md_5.bungee.api.ChatColor;
import org.bukkit.command.CommandSender;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class LegacyRenderer implements MessageRenderer {

    private static final Pattern HEX_COLOR = Pattern.compile("&#([0-9a-fA-F]{6})");

    @Override
    public void send(CommandSender sender, String text) {
        sender.sendMessage(colorize(text));
    }

    private String colorize(String text) {
        Matcher matcher = HEX_COLOR.matcher(text);
        StringBuilder builder = new StringBuilder();
        while (matcher.find()) {
            String replacement = ChatColor.of("#" + matcher.group(1)).toString();
            matcher.appendReplacement(builder, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(builder);
        return ChatColor.translateAlternateColorCodes('&', builder.toString());
    }
}

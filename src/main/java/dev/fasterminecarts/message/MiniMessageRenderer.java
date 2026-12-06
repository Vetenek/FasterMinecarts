package dev.fasterminecarts.message;

import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.command.CommandSender;

final class MiniMessageRenderer implements MessageRenderer {

    private final MiniMessage miniMessage = MiniMessage.miniMessage();

    @Override
    public void send(CommandSender sender, String text) {
        sender.sendMessage(miniMessage.deserialize(LegacyToMiniMessage.convert(text)));
    }
}

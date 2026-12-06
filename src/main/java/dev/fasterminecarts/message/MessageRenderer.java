package dev.fasterminecarts.message;

import org.bukkit.command.CommandSender;

interface MessageRenderer {

    void send(CommandSender sender, String text);
}

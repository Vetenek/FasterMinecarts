package dev.fasterminecarts.command;

import dev.fasterminecarts.config.ConfigManager;
import dev.fasterminecarts.config.SetResult;
import dev.fasterminecarts.message.MessageService;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

public final class FasterMinecartsCommand implements CommandExecutor, TabCompleter {

    private static final String PERMISSION = "fasterminecarts.admin";
    private static final int MAX_SUGGESTIONS = 100;
    private static final List<String> SUBCOMMANDS = List.of("help", "info", "reload", "set", "block");
    private static final List<String> BLOCK_ACTIONS = List.of("add", "remove", "list");
    private static final List<String> MULTIPLIER_SUGGESTIONS = List.of("0.5", "1.0", "1.25", "1.5", "2.0");
    private static final List<String> HELP_KEYS = List.of("help-help", "help-info", "help-reload", "help-set", "help-block");

    private final ConfigManager configManager;
    private final MessageService messages;
    private final InfoPrinter infoPrinter;
    private List<String> blockMaterialNames;

    public FasterMinecartsCommand(ConfigManager configManager, MessageService messages, InfoPrinter infoPrinter) {
        this.configManager = configManager;
        this.messages = messages;
        this.infoPrinter = infoPrinter;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission(PERMISSION)) {
            messages.send(sender, "no-permission");
            return true;
        }
        if (args.length == 0) {
            sendHelp(sender);
            return true;
        }
        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "help" -> sendHelp(sender);
            case "info" -> infoPrinter.print(sender);
            case "reload" -> reload(sender);
            case "set" -> set(sender, args);
            case "block" -> block(sender, args);
            default -> messages.send(sender, "unknown-subcommand");
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission(PERMISSION)) {
            return List.of();
        }
        if (args.length == 1) {
            return filter(SUBCOMMANDS, args[0]);
        }
        String subcommand = args[0].toLowerCase(Locale.ROOT);
        if (subcommand.equals("set")) {
            if (args.length == 2) {
                return filter(configManager.settablePaths(), args[1]);
            }
            if (args.length == 3) {
                return filter(configManager.valueSuggestions(args[1]), args[2]);
            }
            return List.of();
        }
        if (subcommand.equals("block")) {
            return completeBlock(args);
        }
        return List.of();
    }

    private List<String> completeBlock(String[] args) {
        if (args.length == 2) {
            return filter(BLOCK_ACTIONS, args[1]);
        }
        String action = args[1].toLowerCase(Locale.ROOT);
        if (args.length == 3 && action.equals("add")) {
            return filter(blockMaterialNames(), args[2]);
        }
        if (args.length == 3 && action.equals("remove")) {
            return filter(configManager.configuredMaterialNames(), args[2]);
        }
        if (args.length == 4 && action.equals("add")) {
            return filter(MULTIPLIER_SUGGESTIONS, args[3]);
        }
        return List.of();
    }

    private void sendHelp(CommandSender sender) {
        messages.sendPlain(sender, "help-header");
        for (String key : HELP_KEYS) {
            messages.sendPlain(sender, key);
        }
    }

    private void reload(CommandSender sender) {
        configManager.load();
        messages.send(sender, "reloaded");
    }

    private void set(CommandSender sender, String[] args) {
        if (args.length < 3) {
            messages.send(sender, "set-usage");
            return;
        }
        String path = args[1];
        String rawValue = String.join(" ", Arrays.copyOfRange(args, 2, args.length));
        SetResult result = configManager.set(path, rawValue);
        switch (result.status()) {
            case SUCCESS -> messages.send(sender, "set-success", "path", path, "value", result.detail());
            case UNKNOWN_PATH -> messages.send(sender, "set-unknown-path", "path", path);
            case INVALID_VALUE -> messages.send(sender, "set-invalid-value",
                    "path", path,
                    "value", rawValue,
                    "expected", messages.template(result.detail()));
        }
    }

    private void block(CommandSender sender, String[] args) {
        if (args.length < 2) {
            messages.send(sender, "block-usage");
            return;
        }
        switch (args[1].toLowerCase(Locale.ROOT)) {
            case "add" -> addBlock(sender, args);
            case "remove" -> removeBlock(sender, args);
            case "list" -> listBlocks(sender);
            default -> messages.send(sender, "block-usage");
        }
    }

    private void addBlock(CommandSender sender, String[] args) {
        if (args.length < 4) {
            messages.send(sender, "block-usage");
            return;
        }
        Material material = parseBlock(args[2]);
        if (material == null) {
            messages.send(sender, "block-invalid-material", "material", args[2]);
            return;
        }
        Double multiplier = parseMultiplier(args[3]);
        if (multiplier == null) {
            messages.send(sender, "block-invalid-multiplier", "multiplier", args[3]);
            return;
        }
        configManager.setBlockModifier(material, multiplier);
        messages.send(sender, "block-added",
                "material", material.name().toLowerCase(Locale.ROOT),
                "multiplier", String.valueOf(multiplier));
    }

    private void removeBlock(CommandSender sender, String[] args) {
        if (args.length < 3) {
            messages.send(sender, "block-usage");
            return;
        }
        Material material = parseBlock(args[2]);
        if (material == null) {
            messages.send(sender, "block-invalid-material", "material", args[2]);
            return;
        }
        String name = material.name().toLowerCase(Locale.ROOT);
        if (configManager.removeBlockModifier(material)) {
            messages.send(sender, "block-removed", "material", name);
        } else {
            messages.send(sender, "block-not-found", "material", name);
        }
    }

    private void listBlocks(CommandSender sender) {
        Map<String, Double> sorted = new TreeMap<>();
        configManager.settings().blockModifiers().multipliers()
                .forEach((material, multiplier) -> sorted.put(material.name().toLowerCase(Locale.ROOT), multiplier));
        if (sorted.isEmpty()) {
            messages.send(sender, "block-list-empty");
            return;
        }
        messages.sendPlain(sender, "block-list-header");
        sorted.forEach((name, multiplier) -> messages.sendPlain(sender, "block-list-entry",
                "material", name,
                "multiplier", String.valueOf(multiplier)));
    }

    private Material parseBlock(String input) {
        Material material = Material.matchMaterial(input);
        if (material == null || !material.isBlock() || material.isLegacy()) {
            return null;
        }
        return material;
    }

    private Double parseMultiplier(String input) {
        try {
            double value = Double.parseDouble(input);
            return Double.isFinite(value) && value >= 0.0 ? value : null;
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    private List<String> blockMaterialNames() {
        if (blockMaterialNames == null) {
            blockMaterialNames = Arrays.stream(Material.values())
                    .filter(material -> material.isBlock() && !material.isLegacy())
                    .map(material -> material.name().toLowerCase(Locale.ROOT))
                    .sorted()
                    .toList();
        }
        return blockMaterialNames;
    }

    private List<String> filter(List<String> options, String typed) {
        String prefix = typed.toLowerCase(Locale.ROOT);
        return options.stream()
                .filter(option -> option.toLowerCase(Locale.ROOT).startsWith(prefix))
                .limit(MAX_SUGGESTIONS)
                .toList();
    }
}

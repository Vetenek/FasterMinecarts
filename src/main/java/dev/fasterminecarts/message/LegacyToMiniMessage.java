package dev.fasterminecarts.message;

final class LegacyToMiniMessage {

    private static final int HEX_LENGTH = 6;

    private LegacyToMiniMessage() {
    }

    static String convert(String text) {
        StringBuilder output = new StringBuilder(text.length() + 16);
        int index = 0;
        while (index < text.length()) {
            char current = text.charAt(index);
            if (current == '&' && index + 1 < text.length()) {
                int consumed = appendCode(text, index, output);
                if (consumed > 0) {
                    index += consumed;
                    continue;
                }
            }
            output.append(current);
            index++;
        }
        return output.toString();
    }

    private static int appendCode(String text, int index, StringBuilder output) {
        char code = Character.toLowerCase(text.charAt(index + 1));
        if (code == '#') {
            int end = index + 2 + HEX_LENGTH;
            if (end <= text.length() && isHex(text, index + 2, end)) {
                output.append("<reset><#").append(text, index + 2, end).append('>');
                return 2 + HEX_LENGTH;
            }
            return 0;
        }
        String color = colorTag(code);
        if (color != null) {
            output.append("<reset>").append(color);
            return 2;
        }
        String format = formatTag(code);
        if (format != null) {
            output.append(format);
            return 2;
        }
        return 0;
    }

    private static boolean isHex(String text, int start, int end) {
        for (int position = start; position < end; position++) {
            if (Character.digit(text.charAt(position), 16) < 0) {
                return false;
            }
        }
        return true;
    }

    private static String colorTag(char code) {
        return switch (code) {
            case '0' -> "<black>";
            case '1' -> "<dark_blue>";
            case '2' -> "<dark_green>";
            case '3' -> "<dark_aqua>";
            case '4' -> "<dark_red>";
            case '5' -> "<dark_purple>";
            case '6' -> "<gold>";
            case '7' -> "<gray>";
            case '8' -> "<dark_gray>";
            case '9' -> "<blue>";
            case 'a' -> "<green>";
            case 'b' -> "<aqua>";
            case 'c' -> "<red>";
            case 'd' -> "<light_purple>";
            case 'e' -> "<yellow>";
            case 'f' -> "<white>";
            default -> null;
        };
    }

    private static String formatTag(char code) {
        return switch (code) {
            case 'k' -> "<obfuscated>";
            case 'l' -> "<bold>";
            case 'm' -> "<strikethrough>";
            case 'n' -> "<underlined>";
            case 'o' -> "<italic>";
            case 'r' -> "<reset>";
            default -> null;
        };
    }
}

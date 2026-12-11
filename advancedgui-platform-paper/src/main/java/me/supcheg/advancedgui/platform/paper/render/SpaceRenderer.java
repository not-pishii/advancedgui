package me.supcheg.advancedgui.platform.paper.render;

import me.supcheg.advancedgui.api.Advancedgui;
import me.supcheg.advancedgui.resourcepack.SpaceChar;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;

import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static net.minecraft.resources.ResourceLocation.fromNamespaceAndPath;

public class SpaceRenderer implements Renderer<Integer, Component> {
    private static final int POSITIVE_START = 0xF000;
    private static final int NEGATIVE_START = 0xF100;
    private static final int BITS = 12;

    private final Style style = Style.EMPTY.withFont(fromNamespaceAndPath(Advancedgui.NAMESPACE, "spaces"));
    private final List<SpaceChar> positiveChars = chars(POSITIVE_START, 1);
    private final List<SpaceChar> negativeChars = chars(NEGATIVE_START, -1);

    @Override
    public Component render(Integer input) {
        if (input == 0) {
            return Component.empty();
        }

        var dictionary = input > 0 ? positiveChars : negativeChars;
        return Component.literal(renderString(Math.abs(input), dictionary)).setStyle(style);
    }

    public List<SpaceChar> spaceChars() {
        return Stream.concat(positiveChars.stream(), negativeChars.stream()).toList();
    }

    private static List<SpaceChar> chars(int start, int sign) {
        return IntStream.range(0, BITS)
                .mapToObj(bit -> new SpaceChar(sign * (1 << bit), (char) (start + bit)))
                .toList();
    }

    private static String renderString(int value, List<SpaceChar> dictionary) {
        var result = new StringBuilder();
        int remaining = value;
        for (int i = dictionary.size() - 1; i >= 0; i--) {
            var spaceChar = dictionary.get(i);
            int advance = Math.abs(spaceChar.value());
            while (remaining >= advance) {
                result.append(spaceChar.character());
                remaining -= advance;
            }
        }
        return result.toString();
    }
}

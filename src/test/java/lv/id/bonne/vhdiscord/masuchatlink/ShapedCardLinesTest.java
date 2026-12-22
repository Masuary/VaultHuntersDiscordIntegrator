//
// Created by Masuary
// Copyright - 2026
//


package lv.id.bonne.vhdiscord.masuchatlink;


import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.masuary.masuchatlink.api.TooltipSegment;
import lv.id.bonne.vhdiscord.parser.TooltipColorHints;
import lv.id.bonne.vhdiscord.vaulthunters.CardTextViewerLevel;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;


class ShapedCardLinesTest
{
    @Test
    void shapedCardPicturePreservesExactStatLinkAndFooterRuns()
    {
        String statLine = "+13.07 Ability Power";
        String linkLine = "Linked: this card is worth +7.5% more for each Blue card on its diagonals";
        String footerLine = "Tier 1, Blue, Foil, Linked";

        Map<String, List<TooltipColorHints.Run>> recorded = new LinkedHashMap<>();
        recorded.put(statLine, List.of(new TooltipColorHints.Run(statLine, 0xFF00CC, false, false)));
        recorded.put(linkLine, List.of(
            new TooltipColorHints.Run("Linked: this card is worth ", 0xAAAAAA, false, false),
            new TooltipColorHints.Run("+7.5%", 0xFFFFFF, false, false),
            new TooltipColorHints.Run(" more for each ", 0xAAAAAA, false, false),
            new TooltipColorHints.Run("Blue", 0x55FFFF, false, false),
            new TooltipColorHints.Run(" card on its diagonals", 0xAAAAAA, false, false)));
        recorded.put(footerLine, List.of(
            new TooltipColorHints.Run("Tier 1", 0xB0C0FA, false, false),
            new TooltipColorHints.Run(", ", 0x555555, false, false),
            new TooltipColorHints.Run("Blue", 0x55FFFF, false, false),
            new TooltipColorHints.Run(", ", 0x555555, false, false),
            new TooltipColorHints.Run("Foil", 0xC99FFF, false, false),
            new TooltipColorHints.Run(", ", 0x555555, false, false),
            new TooltipColorHints.Run("Linked", 0xAAAAAA, false, false)));

        TooltipColorHints.Hints hints = new TooltipColorHints.Hints(recorded, Map.of());
        String markdown = statLine + "\n" + linkLine + "\n" + footerLine + "\n";

        List<List<TooltipSegment>> lines = MarkdownTooltipLines.convert(
            List.of(new TooltipSegment("Ability Power Card", null, false, false)),
            markdown,
            hints,
            List.of(),
            List.of(new TooltipSegment("The Vault", "#5555FF", false, true)));

        assertEquals(5, lines.size());
        assertEquals(List.of(new TooltipSegment("+13.07 Ability Power", "#FF00CC", false, false)), lines.get(1));
        assertEquals(List.of(
            new TooltipSegment("Linked: this card is worth ", "#AAAAAA", false, false),
            new TooltipSegment("+7.5%", "#FFFFFF", false, false),
            new TooltipSegment(" more for each ", "#AAAAAA", false, false),
            new TooltipSegment("Blue", "#55FFFF", false, false),
            new TooltipSegment(" card on its diagonals", "#AAAAAA", false, false)), lines.get(2));
        assertEquals(List.of(
            new TooltipSegment("Tier 1", "#B0C0FA", false, false),
            new TooltipSegment(", ", "#555555", false, false),
            new TooltipSegment("Blue", "#55FFFF", false, false),
            new TooltipSegment(", ", "#555555", false, false),
            new TooltipSegment("Foil", "#C99FFF", false, false),
            new TooltipSegment(", ", "#555555", false, false),
            new TooltipSegment("Linked", "#AAAAAA", false, false)), lines.get(3));
    }


    @Test
    void viewerLevelThreadLocalSetsAndClears()
    {
        assertNull(CardTextViewerLevel.get());
        CardTextViewerLevel.set(50);
        assertEquals(50, CardTextViewerLevel.get());
        CardTextViewerLevel.set(null);
        assertNull(CardTextViewerLevel.get());
    }
}

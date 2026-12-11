//
// Created by Masuary
// Copyright - 2026
//


package lv.id.bonne.vhdiscord.masuchatlink;


import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import com.masuary.masuchatlink.api.TooltipDeck;
import com.masuary.masuchatlink.api.TooltipSegment;

import iskallia.vault.core.card.Card;
import iskallia.vault.core.card.CardDeck;
import iskallia.vault.core.card.CardEntry;
import iskallia.vault.core.card.CardPos;
import iskallia.vault.core.card.deck.CoreLine;
import iskallia.vault.core.card.deck.CoreLineText;
import iskallia.vault.core.card.deck.DeckCardValues;
import iskallia.vault.core.card.deck.DeckCore;
import iskallia.vault.core.card.deck.DeckRows;
import iskallia.vault.core.card.deck.DeckShape;
import iskallia.vault.init.ModConfigs;
import iskallia.vault.item.CardDeckItem;
import lv.id.bonne.vhdiscord.parser.DeckTooltips;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;


/**
 * Builds a card deck's picture for MasuChatLink: the deck screen (each slot of its layout with the card's face and icon,
 * named as VH's own card models) and the stats under it, written by VH's own deck tooltip on the server (see
 * {@link DeckTooltips}).
 */
public final class DeckPicture
{
    private static final String WHITE = "#FFFFFF";

    private static final String FILLED_SOCKET = "\u2B22";

    private static final String EMPTY_SOCKET = "\u2B21";

    private static final String FILLED_SOCKET_DOT = "\u25CF";

    private static final String EMPTY_SOCKET_DOT = "\u25CB";

    private static final String ITEM_MODEL_PREFIX = "the_vault:";

    private static final String ICON_MODEL_PREFIX = "the_vault:card/icon/";


    private DeckPicture()
    {
    }


    /**
     * The picture of a linked deck.
     *
     * @param deck the deck screen.
     * @param lines the stats lines under it, ending with the mod line.
     */
    public record Picture(TooltipDeck deck, List<List<TooltipSegment>> lines)
    {
    }


    /**
     * Builds the picture of a deck item.
     *
     * @param itemStack the item.
     * @param modLine the mod name line MasuChatLink added, or null.
     * @param linkingPlayer the player who linked the deck, whose greed tier the stats are worked out for, or null.
     * @return the picture, or empty when the item holds no deck.
     */
    public static Optional<Picture> of(ItemStack itemStack, List<TooltipSegment> modLine, ServerPlayer linkingPlayer)
    {
        if (!(itemStack.getItem() instanceof CardDeckItem))
        {
            return Optional.empty();
        }

        return CardDeckItem.getCardDeck(itemStack).filter(DeckTooltips::isDescribable).map(deck ->
        {
            List<List<TooltipSegment>> lines = DeckPicture.statsLines(deck, linkingPlayer);

            if (modLine != null)
            {
                lines.add(modLine);
            }

            return new Picture(DeckPicture.screen(itemStack, deck, DeckPicture.titleOf(itemStack)), lines);
        });
    }


    /**
     * The deck's name as its screen shows it, without the socket marks the item name ends with.
     *
     * @param itemStack the deck item.
     * @return the title.
     */
    private static String titleOf(ItemStack itemStack)
    {
        return itemStack.getHoverName().getString().replaceAll("\\s*\\([^)]*\\)\\s*$", "").strip();
    }


    /**
     * Every slot of the deck's layout, with the card in it where there is one, plus optional 4.0.2+ deck icon, perk,
     * foil flags, and installed core details.
     *
     * @param itemStack the deck item.
     * @param deck the deck.
     * @param title the deck's title.
     * @return the deck screen.
     */
    private static TooltipDeck screen(ItemStack itemStack, CardDeck deck, String title)
    {
        boolean shapedModel = DeckTooltips.hasShapedDeckModel();
        Set<CardPos> positions = deck.getSlots();
        int minimumX = positions.stream().mapToInt(position -> position.x).min().orElse(0);
        int minimumY = positions.stream().mapToInt(position -> position.y).min().orElse(0);
        int columns = positions.stream().mapToInt(position -> position.x).max().orElse(0) - minimumX + 1;
        int rows = positions.stream().mapToInt(position -> position.y).max().orElse(0) - minimumY + 1;
        List<TooltipDeck.Slot> slots = new ArrayList<>();

        for (CardPos position : positions)
        {
            Optional<Card> card = deck.getCard(position).filter(content -> !content.getEntries().isEmpty());
            String face = card.map(DeckPicture::faceOf).orElse(null);
            String icon = face == null ? null : card.map(DeckPicture::iconOf).orElse(null);
            double iconTop = card.map(DeckPicture::iconTopOf).orElse(0.0);
            boolean arcane = position.allowedGroups != null && position.allowedGroups.contains("Arcane");
            boolean foil = shapedModel && card.map(DeckCardValues::isFoil).orElse(false);
            slots.add(new TooltipDeck.Slot(position.x - minimumX, position.y - minimumY, face, icon, iconTop, arcane, foil, false));
        }

        if (!shapedModel)
        {
            return new TooltipDeck(title, columns, rows, slots);
        }

        String deckIcon = DeckPicture.deckIconOf(itemStack);
        String perk = DeckRows.shapeOf(deck)
            .flatMap(DeckShape::deckPerk)
            .map(value -> value.text(value.strength(deck)))
            .orElse(null);
        TooltipDeck.Core core = DeckPicture.coreOf(deck);
        return new TooltipDeck(title, columns, rows, slots, deckIcon, perk, null, core);
    }


    private static String deckIconOf(ItemStack itemStack)
    {
        String lookId = CardDeckItem.getId(itemStack);
        if (lookId == null || lookId.isBlank())
        {
            return null;
        }
        return ModConfigs.CARD_DECK.getLookModelId(lookId)
            .map(Object::toString)
            .map(DeckPicture::modelLeaf)
            .orElse(null);
    }


    private static TooltipDeck.Core coreOf(CardDeck deck)
    {
        DeckCore core = deck.getCore();
        if (core == null)
        {
            return null;
        }

        List<DeckRows.LineState> states = DeckRows.coreLines(deck);
        List<TooltipDeck.CoreLine> coreLines = new ArrayList<>();
        boolean hasRequirement = false;
        boolean allRequirementsMet = true;

        for (DeckRows.LineState state : states)
        {
            CoreLine line = state.line();
            Component headline = CoreLineText.headline(line);
            String color = DeckPicture.firstColourHex(headline, CoreLineText.lineInk(line));
            String requirement = null;
            Boolean met = null;

            if (line.kind().isStat() && state.progress() != null)
            {
                requirement = CoreLineText.requirement(line, state.progress()).getString();
                met = state.met();
                hasRequirement = true;
                if (!state.met())
                {
                    allRequirementsMet = false;
                }
            }

            coreLines.add(new TooltipDeck.CoreLine(headline.getString(), color, requirement, met));
        }

        String color = String.format("#%06X", core.nameColour() & 0xFFFFFF);
        String icon = DeckPicture.modelLeaf(core.modelId());
        Boolean active = hasRequirement ? allRequirementsMet : null;
        return new TooltipDeck.Core(core.name(), color, icon, core.greed(), active, coreLines);
    }


    private static String firstColourHex(Component component, int fallbackRgb)
    {
        String[] found = new String[1];
        component.visit((style, text) ->
        {
            if (found[0] == null && !text.isBlank() && style.getColor() != null)
            {
                found[0] = String.format("#%06X", style.getColor().getValue() & 0xFFFFFF);
            }
            return Optional.empty();
        }, Style.EMPTY);
        return found[0] != null ? found[0] : String.format("#%06X", fallbackRgb & 0xFFFFFF);
    }


    private static String modelLeaf(String model)
    {
        if (model == null || model.isBlank())
        {
            return null;
        }
        int hash = model.indexOf('#');
        String stripped = hash >= 0 ? model.substring(0, hash) : model;
        int colon = stripped.indexOf(':');
        if (colon >= 0)
        {
            stripped = stripped.substring(colon + 1);
        }
        int slash = stripped.lastIndexOf('/');
        String leaf = slash >= 0 ? stripped.substring(slash + 1) : stripped;
        return leaf.isBlank() ? null : leaf;
    }


    /**
     * The card's face model, by VH's card renderer: wild cards by all their colours, other kinds by colour (and tier).
     *
     * @param card the card.
     * @return the model name under {@code the_vault:card/}, or null for a card without a colour (the game cycles those).
     */
    private static String faceOf(Card card)
    {
        CardEntry.Color colour = card.getFirstColor();

        if (colour == null)
        {
            return null;
        }

        String name = colour.name().toLowerCase();

        if (card.hasGroup("Wild"))
        {
            StringBuilder colours = new StringBuilder();

            for (CardEntry.Color value : CardEntry.Color.values())
            {
                if (card.getColors().contains(value))
                {
                    colours.append(value.name().toLowerCase()).append('_');
                }
            }

            return colours + "wild";
        }

        if (card.hasGroup("Arcane"))
        {
            return name + "_arcane";
        }

        if (card.hasGroup("Temporal"))
        {
            return name + "_temporal_" + card.getTier();
        }

        if (card.hasGroup("Resource"))
        {
            return name + "_resource";
        }

        if (card.hasGroup("Evolution"))
        {
            return name + "_evolution_" + card.getTier();
        }

        if (card.hasGroup("Greed"))
        {
            return "greed";
        }

        return name + "_" + card.getTier();
    }


    /**
     * The card's icon: a card icon model ({@code the_vault:card/icon/thorns} is {@code thorns}) or, on resource cards, an
     * item model ({@code the_vault:vault_silver} is {@code item_vault_silver}).
     *
     * @param card the card.
     * @return the icon name, or null when the card has no icon the picture knows.
     */
    private static String iconOf(Card card)
    {
        String model = card.getFirstModel();

        if (model == null)
        {
            return null;
        }

        int variant = model.indexOf('#');
        String location = model.substring(0, variant < 0 ? model.length() : variant);

        if (location.startsWith(ICON_MODEL_PREFIX))
        {
            return location.substring(ICON_MODEL_PREFIX.length());
        }

        if (location.startsWith(ITEM_MODEL_PREFIX) && location.indexOf('/') < 0)
        {
            return "item_" + location.substring(ITEM_MODEL_PREFIX.length());
        }

        return null;
    }


    /**
     * Where VH's card renderer puts the half-size icon: its top as a fraction of the card's height.
     *
     * @param card the card.
     * @return the fraction.
     */
    private static double iconTopOf(Card card)
    {
        if (card.hasGroup("Wild") || card.hasGroup("Arcane") || card.hasGroup("Temporal"))
        {
            return 0.235;
        }

        if (card.hasGroup("Resource"))
        {
            return 0.25;
        }

        return 0.125;
    }


    /**
     * The deck's stats as the game's deck tooltip writes them: attributes, resource card rewards, sockets and what each
     * modifier does.
     *
     * @param deck the deck.
     * @param greedTier the greed tier the attributes' greed bonus is worked out for.
     * @return the lines.
     */
    private static List<List<TooltipSegment>> statsLines(CardDeck deck, ServerPlayer linkingPlayer)
    {
        List<List<TooltipSegment>> lines = new ArrayList<>();

        for (Component line : DeckTooltips.deckLines(deck, linkingPlayer))
        {
            lines.add(DeckPicture.segmentsOf(line));
        }

        return lines;
    }


    /**
     * A component's text runs with their colours, neighbours of the same look joined.
     *
     * @param component the component.
     * @return the segments.
     */
    private static List<TooltipSegment> segmentsOf(Component component)
    {
        List<TooltipSegment> segments = new ArrayList<>();
        component.visit((style, text) ->
        {
            if (!text.isEmpty())
            {
                text = text.replace(FILLED_SOCKET, FILLED_SOCKET_DOT).replace(EMPTY_SOCKET, EMPTY_SOCKET_DOT);
                TextColor colour = style.getColor();
                String hex = colour == null ? WHITE : String.format("#%06X", colour.getValue() & 0xFFFFFF);
                int last = segments.size() - 1;

                if (last >= 0 && segments.get(last).color().equals(hex) && segments.get(last).bold() == style.isBold() &&
                    segments.get(last).italic() == style.isItalic())
                {
                    TooltipSegment previous = segments.get(last);
                    segments.set(last, new TooltipSegment(previous.text() + text, hex, style.isBold(), style.isItalic()));
                }
                else
                {
                    segments.add(new TooltipSegment(text, hex, style.isBold(), style.isItalic()));
                }
            }

            return Optional.empty();
        }, Style.EMPTY);

        int last = segments.size() - 1;

        if (last >= 0)
        {
            TooltipSegment trailing = segments.get(last);
            segments.set(last, new TooltipSegment(trailing.text().stripTrailing(), trailing.color(), trailing.bold(), trailing.italic()));
        }

        return segments;
    }
}

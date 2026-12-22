//
// Created by Masuary
// Copyright - 2026
//


package lv.id.bonne.vhdiscord.vaulthunters;


/**
 * The clamped vault level the card tooltip being built on this thread is scaled for; the game reads the client player's
 * own vault level, which a dedicated server does not have. The card tooltip sets it around {@code DeckCardText.addStatCard}
 * and {@code MixinDeckCardValues} returns it from {@code DeckCardValues.viewerLevel()}.
 */
public final class CardTextViewerLevel
{
    private static final ThreadLocal<Integer> VIEWER_LEVEL = new ThreadLocal<>();


    private CardTextViewerLevel()
    {
    }


    /**
     * The clamped vault level requested for the card tooltip being built on this thread, or null outside one.
     *
     * @return the vault level, or null.
     */
    public static Integer get()
    {
        return VIEWER_LEVEL.get();
    }


    /**
     * Sets (or clears when null) the vault level for card tooltips built next on this thread.
     *
     * @param vaultLevel the clamped vault level, or null to restore default behaviour.
     */
    public static void set(Integer vaultLevel)
    {
        if (vaultLevel == null)
        {
            VIEWER_LEVEL.remove();
        }
        else
        {
            VIEWER_LEVEL.set(vaultLevel);
        }
    }
}

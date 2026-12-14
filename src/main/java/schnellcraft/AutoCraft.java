package schnellcraft;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.RecipeBookMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.display.RecipeDisplayId;

/**
 * Nach einem Shift-Klick auf ein Rezept im Rezeptbuch: Ergebnis nehmen, Zutaten
 * erneut platzieren (dasselbe Paket wie beim normalen Klick), bis nichts mehr da ist.
 * Hoechstens eine Aktion pro Tick.
 */
public final class AutoCraft {
    private static boolean active;
    private static boolean internal;
    private static int containerId;
    private static RecipeDisplayId recipe;
    private static int idle;
    private static boolean movedLastTick;
    private static int lastCount;

    private AutoCraft() {}

    /** Wird vom Mixin aufgerufen, wenn das Spiel ein Rezept platziert. */
    public static void onPlace(int cid, RecipeDisplayId id, boolean useMaxItems) {
        if (internal) return;
        if (!useMaxItems) {
            active = false;
            return;
        }
        active = true;
        containerId = cid;
        recipe = id;
        idle = 1; // Antwort des Servers abwarten, nicht doppelt platzieren
        movedLastTick = false;
    }

    static void tick(Minecraft mc) {
        if (!active) return;

        LocalPlayer player = mc.player;
        if (player == null
                || mc.gameMode == null
                || mc.screen == null
                || player.containerMenu.containerId != containerId
                || !(player.containerMenu instanceof RecipeBookMenu menu)) {
            active = false;
            return;
        }

        int resultIndex = menu.getResultSlotIndex();
        ItemStack result = menu.getSlot(resultIndex).getItem();

        if (!result.isEmpty()) {
            // Inventar voll: Ergebnis bleibt liegen -> aufhoeren.
            if (movedLastTick && result.getCount() == lastCount) {
                active = false;
                return;
            }
            lastCount = result.getCount();
            mc.gameMode.handleInventoryMouseClick(containerId, resultIndex, 0, ClickType.QUICK_MOVE, player);
            movedLastTick = true;
            idle = 0;
            return;
        }
        movedLastTick = false;

        int gridSize = menu.getGridWidth() * menu.getGridHeight();
        boolean gridEmpty = true;
        for (int i = 1; i <= gridSize; i++) {
            if (!menu.getSlot(i).getItem().isEmpty()) {
                gridEmpty = false;
                break;
            }
        }

        if (!gridEmpty) {
            // Zutaten liegen da, Ergebnis kommt gleich.
            idle++;
            if (idle > 20) active = false;
            return;
        }

        if (idle == 0) {
            internal = true;
            try {
                mc.gameMode.handlePlaceRecipe(containerId, recipe, true);
            } finally {
                internal = false;
            }
        }
        idle++;
        if (idle > 8) active = false; // nichts mehr platziert -> Zutaten aufgebraucht
    }
}

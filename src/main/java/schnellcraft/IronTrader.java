package schnellcraft;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.MerchantScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundSelectTradePacket;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;

/**
 * Sucht den Trade Eisenbarren -> Smaragd und handelt ihn durch.
 * Es werden nur die Pakete gesendet, die auch beim normalen Klicken entstehen
 * (Trade auswaehlen, Ergebnis per Shift-Klick nehmen). Keine Zustaende zwischen Villagern.
 */
final class IronTrader {
    private static final int RESULT_SLOT = 2;

    private static boolean active;
    private static int containerId;
    private static int tradeIndex;
    private static boolean selectedLastTick;
    private static boolean movedLastTick;
    private static int lastCount;

    private IronTrader() {}

    static void start(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player == null || !(player.containerMenu instanceof MerchantMenu menu)) return;

        MerchantOffers offers = menu.getOffers();
        int found = -1;
        for (int i = 0; i < offers.size(); i++) {
            MerchantOffer offer = offers.get(i);
            if (offer.getCostA().is(Items.IRON_INGOT) && offer.getResult().is(Items.EMERALD)) {
                found = i;
                break;
            }
        }

        if (found < 0) {
            active = false;
            mc.gui.setOverlayMessage(Component.translatable("message.schnellcraft.no_iron_trade"), false);
            return;
        }

        active = true;
        containerId = menu.containerId;
        tradeIndex = found;
        selectedLastTick = false;
        movedLastTick = false;
    }

    static void tick(Minecraft mc) {
        if (!active) return;

        LocalPlayer player = mc.player;
        if (player == null
                || mc.gameMode == null
                || mc.getConnection() == null
                || !(mc.screen instanceof MerchantScreen)
                || player.containerMenu.containerId != containerId
                || !(player.containerMenu instanceof MerchantMenu menu)) {
            active = false;
            return;
        }

        MerchantOffers offers = menu.getOffers();
        if (tradeIndex >= offers.size() || offers.get(tradeIndex).isOutOfStock()) {
            active = false;
            return;
        }

        ItemStack result = menu.getSlot(RESULT_SLOT).getItem();

        if (!result.isEmpty()) {
            // Inventar voll: Ergebnis bleibt unveraendert liegen -> aufhoeren.
            if (movedLastTick && result.getCount() == lastCount) {
                active = false;
                return;
            }
            lastCount = result.getCount();
            mc.gameMode.handleInventoryMouseClick(containerId, RESULT_SLOT, 0, ClickType.QUICK_MOVE, player);
            movedLastTick = true;
            selectedLastTick = false;
            return;
        }

        movedLastTick = false;

        // Trade wurde ausgewaehlt, aber es entsteht kein Ergebnis: Eisen ist alle.
        if (selectedLastTick) {
            active = false;
            return;
        }

        menu.setSelectionHint(tradeIndex);
        menu.tryMoveItems(tradeIndex);
        mc.getConnection().send(new ServerboundSelectTradePacket(tradeIndex));
        selectedLastTick = true;
    }
}

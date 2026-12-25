package com.sagakenichi.playerheadslite;

import java.util.List;
import java.util.Set;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryView;
import org.bukkit.scheduler.BukkitScheduler;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.mockito.Mockito.*;

class HeadGuiListenerTest {
    private final PlayerHeadsLitePlugin plugin = mock(PlayerHeadsLitePlugin.class);
    private final HeadGui gui = mock(HeadGui.class);
    private final HeadGuiListener listener = new HeadGuiListener(plugin, null, null, gui);
    private final InventoryView view = mock(InventoryView.class);
    private final Inventory top = mock(Inventory.class);
    private final HeadSelectionHolder holder = new HeadSelectionHolder(1, List.of());

    private void setupView() {
        when(view.getTopInventory()).thenReturn(top);
        when(top.getHolder()).thenReturn(holder);
        when(top.getSize()).thenReturn(54);
    }

    @Test void dragIntoTopCancelledButBottomOnlyAllowed() {
        setupView();
        var drag = mock(InventoryDragEvent.class);
        when(drag.getView()).thenReturn(view);
        when(drag.getRawSlots()).thenReturn(Set.of(2, 58));
        listener.onInventoryDrag(drag);
        verify(drag).setCancelled(true);
        var bottom = mock(InventoryDragEvent.class);
        when(bottom.getView()).thenReturn(view);
        when(bottom.getRawSlots()).thenReturn(Set.of(55, 58));
        listener.onInventoryDrag(bottom);
        verify(bottom, never()).setCancelled(true);
    }

    @Test void navigationDeferredAndStaleClickIgnored() {
        setupView();
        var server = mock(Server.class);
        var scheduler = mock(BukkitScheduler.class);
        when(plugin.getServer()).thenReturn(server);
        when(server.getScheduler()).thenReturn(scheduler);
        var player = mock(Player.class);
        when(player.isOnline()).thenReturn(true);
        when(player.hasPermission(PHeadCommand.PERMISSION)).thenReturn(true);
        when(player.getOpenInventory()).thenReturn(view);
        var click = mock(InventoryClickEvent.class);
        when(click.getView()).thenReturn(view);
        when(click.getWhoClicked()).thenReturn(player);
        when(click.getRawSlot()).thenReturn(HeadGui.PREVIOUS_SLOT);
        listener.onInventoryClick(click);
        verify(click).setCancelled(true);
        verifyNoInteractions(gui);
        var task = ArgumentCaptor.forClass(Runnable.class);
        verify(scheduler).runTask(eq(plugin), task.capture());
        task.getValue().run();
        verify(gui).open(player, 0);
        when(top.getHolder()).thenReturn(new HeadSelectionHolder(0, List.of()));
        task.getValue().run();
        verifyNoMoreInteractions(gui);
    }
}

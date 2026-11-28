package com.kawaii;

import java.util.ArrayDeque;
import java.util.Queue;
import java.util.concurrent.atomic.AtomicInteger;
import net.runelite.api.Client;
import net.runelite.api.SpriteID;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.widgets.Widget;
import net.runelite.api.widgets.WidgetType;
import net.runelite.client.callback.ClientThread;
import org.junit.Test;
import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class KawaiiWidgetSkinTest {
    private final Client client=mock(Client.class);
    private final Queue<Runnable> queued=new ArrayDeque<>();
    private final ClientThread thread=new ClientThread() {
        @Override public void invokeLater(Runnable action) { queued.add(action); }
    };
    private final KawaiiWidgetSkin skin=new KawaiiWidgetSkin(client,thread);

    private Widget background(int opacity) {
        Widget w=mock(Widget.class);
        when(w.getItemId()).thenReturn(-1);
        when(w.getType()).thenReturn(WidgetType.GRAPHIC);
        when(w.getSpriteId()).thenReturn(SpriteID.DIALOG_BACKGROUND);
        AtomicInteger value=new AtomicInteger(opacity);
        when(w.getOpacity()).thenAnswer(call->value.get());
        doAnswer(call->{value.set(call.getArgument(0)); return null;}).when(w).setOpacity(anyInt());
        return w;
    }

    @Test public void lateBankFrameBecomesOpaqueAndRestoresLatestScriptOpacity() {
        skin.startUp(); skin.apply();
        Widget frame=background(100);
        when(client.getWidget(InterfaceID.Bankmain.FRAME)).thenReturn(frame);
        skin.apply(); assertEquals(0,frame.getOpacity());
        frame.setOpacity(80); skin.apply(); assertEquals(0,frame.getOpacity());
        skin.shutDown(); queued.remove().run(); assertEquals(80,frame.getOpacity());
    }

    @Test public void backgroundTraversalPreservesItemGhostsAndDoesNotChangeInteraction() {
        Widget root=background(100), item=background(128);
        when(item.getItemId()).thenReturn(4151);
        when(root.getChildren()).thenReturn(new Widget[]{item,root});
        when(client.getWidget(InterfaceID.Bankmain.FRAME)).thenReturn(root);
        skin.startUp(); skin.apply();
        assertEquals(0,root.getOpacity()); assertEquals(128,item.getOpacity());
        verify(item,never()).setOpacity(anyInt());
        verify(root,never()).setHidden(anyBoolean());
        verify(root,never()).setItemId(anyInt());
    }

    @Test public void closedFramesRestoreAndNewerOverridesAreKept() {
        Widget old=background(100), replacement=background(90);
        when(client.getWidget(InterfaceID.Bankmain.FRAME)).thenReturn(old);
        skin.startUp(); skin.apply();
        when(client.getWidget(InterfaceID.Bankmain.FRAME)).thenReturn(replacement);
        skin.apply(); assertEquals(100,old.getOpacity()); assertEquals(0,replacement.getOpacity());
        replacement.setOpacity(55);
        skin.shutDown(); queued.remove().run(); assertEquals(55,replacement.getOpacity());
        skin.apply(); assertEquals(55,replacement.getOpacity());
    }

    @Test public void resizableSidebarRectangleGetsSolidFabricAndRestoresItsColor() {
        Widget root=background(0), rectangle=background(100);
        when(root.getType()).thenReturn(WidgetType.LAYER);
        when(root.getChildren()).thenReturn(new Widget[]{rectangle});
        when(rectangle.getType()).thenReturn(WidgetType.RECTANGLE);
        when(rectangle.isFilled()).thenReturn(true);
        when(rectangle.getParentId()).thenReturn(InterfaceID.ToplevelPreEoc.SIDE_BACKGROUND);
        AtomicInteger color=new AtomicInteger(0x112233);
        when(rectangle.getTextColor()).thenAnswer(call->color.get());
        doAnswer(call->{color.set(call.getArgument(0)); return null;}).when(rectangle).setTextColor(anyInt());
        when(client.getWidget(InterfaceID.ToplevelPreEoc.SIDE_BACKGROUND)).thenReturn(root);
        skin.startUp(); skin.apply();
        assertEquals(0,rectangle.getOpacity()); assertEquals(KawaiiWidgetSkin.PANEL_COLOR,color.get());
        skin.shutDown(); queued.remove().run();
        assertEquals(100,rectangle.getOpacity()); assertEquals(0x112233,color.get());
    }
}

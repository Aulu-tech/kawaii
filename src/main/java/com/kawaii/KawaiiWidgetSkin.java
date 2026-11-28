package com.kawaii;

import java.util.*;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Client;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.widgets.Widget;
import net.runelite.api.widgets.WidgetType;
import net.runelite.client.callback.ClientThread;

/** Opaque native-widget backgrounds. Never draws over items or changes click handling. */
@Singleton
final class KawaiiWidgetSkin {
    static final int PANEL_COLOR = 0x403449;
    static final int[] ROOTS = {
        InterfaceID.Bankmain.FRAME, InterfaceID.Shopmain.FRAME,
        InterfaceID.Trademain.FRAME, InterfaceID.Equipment.FRAME,
        InterfaceID.ToplevelOsrsStretch.SIDE_BACKGROUND,
        InterfaceID.ToplevelPreEoc.SIDE_BACKGROUND
    };
    private final Client client;
    private final ClientThread thread;
    private final Map<Widget, State> owned = new IdentityHashMap<>();
    private volatile boolean enabled;

    @Inject KawaiiWidgetSkin(Client client, ClientThread thread) { this.client=client; this.thread=thread; }
    void startUp() { enabled=true; }
    void shutDown() { enabled=false; thread.invokeLater(this::restore); }

    void apply() {
        if(!enabled) return;
        Set<Widget> seen=Collections.newSetFromMap(new IdentityHashMap<>());
        for(int id:ROOTS) visit(client.getWidget(id),seen,0);
        Iterator<Map.Entry<Widget,State>> iterator=owned.entrySet().iterator();
        while(iterator.hasNext()) {
            Map.Entry<Widget,State> entry=iterator.next();
            if(!seen.contains(entry.getKey())) { entry.getValue().restore(entry.getKey()); iterator.remove(); }
        }
    }

    private void visit(Widget widget, Set<Widget> seen, int depth) {
        if(widget==null || depth>6 || seen.size()>=256 || !seen.add(widget)) return;
        // Inventory items can also be graphic widgets. Their drag/ghost opacity belongs to the game.
        if(widget.getItemId()>=0) return;
        KawaiiUiArt.Kind kind=KawaiiUiSprites.ALL.get(widget.getSpriteId());
        boolean background=widget.getType()==WidgetType.GRAPHIC && KawaiiUiArt.opaqueBackground(kind);
        boolean sidebar=widget.getId()==InterfaceID.ToplevelPreEoc.SIDE_BACKGROUND
            || widget.getId()==InterfaceID.ToplevelOsrsStretch.SIDE_BACKGROUND;
        boolean rectangle=widget.getType()==WidgetType.RECTANGLE && widget.isFilled()
            && (sidebar || widget.getParentId()==InterfaceID.ToplevelPreEoc.SIDE_BACKGROUND
                || widget.getParentId()==InterfaceID.ToplevelOsrsStretch.SIDE_BACKGROUND);
        if(background || rectangle) {
            State state=owned.computeIfAbsent(widget,w->new State());
            state.opaque(widget);
            if(rectangle) state.color(widget,PANEL_COLOR);
        }
        // Only descendants of dedicated background/frame roots, never whole bank item trees.
        visitChildren(widget.getChildren(),seen,depth);
        visitChildren(widget.getStaticChildren(),seen,depth);
    }

    private void visitChildren(Widget[] children, Set<Widget> seen, int depth) {
        if(children!=null) for(Widget child:children) visit(child,seen,depth+1);
    }

    void restore() {
        owned.forEach((widget,state)->state.restore(widget)); owned.clear();
    }

    private static final class State {
        Integer opacityBefore, colorBefore;
        int appliedColor;
        void opaque(Widget widget) {
            if(widget.getOpacity()!=0) { opacityBefore=widget.getOpacity(); widget.setOpacity(0); }
        }
        void color(Widget widget,int color) {
            if(widget.getTextColor()!=color) { colorBefore=widget.getTextColor(); appliedColor=color; widget.setTextColor(color); }
        }
        void restore(Widget widget) {
            if(opacityBefore!=null && widget.getOpacity()==0) widget.setOpacity(opacityBefore);
            if(colorBefore!=null && widget.getTextColor()==appliedColor) widget.setTextColor(colorBefore);
        }
    }
}

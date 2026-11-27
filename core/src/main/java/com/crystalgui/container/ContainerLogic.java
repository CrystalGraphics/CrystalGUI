package com.crystalgui.container;

import com.crystalgraphics.mc.container.CgItemStorage;
import com.crystalgraphics.mc.container.CgMenus;
import com.crystalgraphics.mc.item.CgItemStack;

import java.util.function.Function;

/** A type's rules over one layout and its storages: what both sides of an open container answer the host with. */
abstract class ContainerLogic implements CgMenus.Logic {

    ContainerType.Layout layout;
    CgItemStorage[] storages;

    ContainerLogic() {
    }

    ContainerLogic(ContainerType.Layout layout, Function<ContainerType.Group, CgItemStorage> given) {
        bind(layout, given);
    }

    /** Each group's storage: {@code given}'s, or plain slots where it gives none. */
    final void bind(ContainerType.Layout layout, Function<ContainerType.Group, CgItemStorage> given) {
        this.layout = layout;
        this.storages = new CgItemStorage[layout.type.groups().size()];
        for (int g = 0; g < storages.length; g++) {
            CgItemStorage made = given.apply(layout.type.groups().get(g));
            storages[g] = made != null ? made : CgItemStorage.list(layout.count(g));
        }
    }

    @Override
    public int size() {
        return layout.size();
    }

    @Override
    public CgItemStorage storage(int slot) {
        return storages[layout.groupIndexOf(slot)];
    }

    @Override
    public int index(int slot) {
        return layout.storageIndex(slot);
    }

    @Override
    public boolean accepts(int slot, CgItemStack stack) {
        return layout.groupOf(slot).accepts().test(stack);
    }

    @Override
    public boolean takes(int slot, CgItemStack stack) {
        return layout.groupOf(slot).takes().test(stack);
    }

    @Override
    public int maxStack(int slot) {
        return layout.groupOf(slot).maxStack();
    }

    @Override
    public int[] quickMove(int slot) {
        return layout.type.quickMove().targets(layout, slot);
    }

    /** None: what a screen reads is a field of its application's state. */
    @Override
    public int dataCount() {
        return 0;
    }

    @Override
    public String dataName(int i) {
        throw new IndexOutOfBoundsException("no data slots: " + i);
    }
}

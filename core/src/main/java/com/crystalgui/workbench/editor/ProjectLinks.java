package com.crystalgui.workbench.editor;

import com.crystalgui.fs.CgFileSystemException;
import com.crystalgui.fs.CgPath;

import org.jetbrains.annotations.Nullable;

/** What an address written in a page means inside its project. */
public final class ProjectLinks {

    private ProjectLinks() {
    }

    /** The file {@code address} means from the page {@code here}, by way of nothing outside the project; null where it is none. */
    @Nullable
    public static CgPath file(@Nullable CgPath here, String address) {
        String name = address.replaceFirst("[?#].*$", "").replace("%20", " ");
        if (here == null || name.isEmpty() || name.indexOf(':') >= 0) return null;
        CgPath folder = name.startsWith("/") ? CgPath.of(here.project(), "") : here.parent();
        try {
            return folder == null ? null : folder.resolve(name.startsWith("/") ? name.substring(1) : name);
        } catch (CgFileSystemException outside) {
            return null;
        }
    }

    /** The part of a page an address goes to, empty for none. */
    public static String part(String address) {
        int hash = address.indexOf('#');
        return hash < 0 ? "" : address.substring(hash + 1);
    }
}

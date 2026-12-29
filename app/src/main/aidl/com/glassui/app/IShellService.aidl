package com.glassui.app;

interface IShellService {
    void destroy() = 16777114; // Transaction id fixed by Shizuku.

    /** toggle is a ShellToggle name, so no other command can be asked for. */
    boolean set(String toggle, boolean on) = 1;
}

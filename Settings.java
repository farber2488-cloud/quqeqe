package com.quickmine;

/** Per-player settings chosen in the tilde menu. The client keeps one copy and sends it to the server. */
public final class Settings {
    /** Highest value the slider in the menu can reach. The server config can lower it further. */
    public static final int UI_MAX_BLOCKS = 512;

    public boolean veinMining = false;
    public boolean treeChopping = false;
    public int maxBlocks = 64;
    public boolean fastBuild = false;
    /** Index into {@link BuildPiece#values()}. */
    public int piece = 0;

    public Settings copy() {
        Settings s = new Settings();
        s.veinMining = veinMining;
        s.treeChopping = treeChopping;
        s.maxBlocks = maxBlocks;
        s.fastBuild = fastBuild;
        s.piece = piece;
        return s;
    }
}

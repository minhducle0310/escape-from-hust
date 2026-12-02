package coreclash.game;

public enum GameMode {
    DUEL, BOSS, HIVE, SOLO_BOSS, SOLO_HIVE;

    public boolean solo() { return this == SOLO_BOSS || this == SOLO_HIVE; }
    public boolean forest() { return this == HIVE || this == SOLO_HIVE; }
}

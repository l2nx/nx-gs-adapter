package app.l2nx.gs.adapter.api.spi.model.appsettings;

public enum ReviveTownMode {
    NATIVE,
    /**
     * A random spot of {@link ReviveRules#townSpotPools()} no running app session holds, else any of them; a
     * character with negative reputation (karma on HighFive) still takes {@link #NATIVE}.
     */
    SPOT_POOL
}

package com.Ruinfall.frontend.network;

import java.util.ArrayList;
import java.util.List;

public class LeaderboardResult {
    public String levelId;
    public final List<LeaderboardEntry> entries = new ArrayList<>();
    public PersonalBest playerBest;
}

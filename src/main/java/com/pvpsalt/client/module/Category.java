package com.pvpsalt.client.module;

public enum Category {
    COMBAT("Combat"), HUD("HUD"), VISUALS("Visuals"), UTILITY("Utility");

    public final String label;
    Category(String label) { this.label = label; }
}

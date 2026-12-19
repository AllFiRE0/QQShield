/*
 * Decompiled with CFR 0.152.
 */
package dev.qqshield.model;

public enum Phase {
    PVE,
    PVP;


    public Phase opposite() {
        return this == PVE ? PVP : PVE;
    }
}

package com.example.mymod;

/** One file, as this app knows it. */
public final class Saved {

    public final String name;
    public final String picture;
    public final int size;
    /** How many days ago. */
    public final int days;

    public Saved(String name, String picture, int size, int days) {
        this.name = name;
        this.picture = picture;
        this.size = size;
        this.days = days;
    }
}

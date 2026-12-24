package com.example.mymod;

public final class Album {

    public static final Album[] ALL = {
            new Album("Paper Lanterns", "Priya Rao", 2021, "paper-lanterns"),
            new Album("Low Tide", "The Lakesides", 2016, "low-tide"),
            new Album("Night Bus", "Leo and Mia", 2023, "night-bus"),
            new Album("Northern Kitchen", "Ada Holm", 2009, "northern-kitchen"),
            new Album("Small Machines", "Noah Finch", 2019, "small-machines"),
            new Album("A Year of Rain", "Zoe Marsh", 2012, "a-year-of-rain")};

    public final String title;
    public final String by;
    public final int year;
    /** The class of its cover, which the stylesheet gives a picture. */
    public final String cover;

    private Album(String title, String by, int year, String cover) {
        this.title = title;
        this.by = by;
        this.year = year;
        this.cover = cover;
    }
}

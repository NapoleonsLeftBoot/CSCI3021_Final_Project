package com.mycompany.holidaily.model;

public class Theme {
    private final int id;
    private final String name;
    private final String date;   // It is formatted like "2026-11-29"

    public Theme(int id, String name, String date) {
        this.id = id;
        this.name = name;
        this.date = date;
    }

    public int getId() { return id; }
    public String getName() { return name; }
    public String getDate() { return date; }
}
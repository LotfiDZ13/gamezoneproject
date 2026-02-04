package com.dz.gamezone;

import com.google.gson.annotations.SerializedName;

public class Movie {
    @SerializedName("name")
    public String name;

    @SerializedName("logo")
    public String logo;

    @SerializedName("url")
    public String pageUrl;

    @SerializedName("badge")
    public String badge;

    @SerializedName("story")
    public String story;

    @SerializedName("rating")
    public String rating;

    @SerializedName("genre")
    public String genre;

    @SerializedName("is_series")
    public boolean isSeries;

    @SerializedName("series_url")
    public String seriesUrl;

    @Override
    public String toString() {
        return name; // Required for the Spinner (dropdown) to show names
    }
}
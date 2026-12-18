package by.park.vacancy.model;

import java.util.Objects;

public final class Company {

    private final String name;
    private final String website;
    private final String parkProfileUrl;

    public Company(String name, String website, String parkProfileUrl) {
        this.name = Objects.requireNonNull(name, "name");
        this.website = website;
        this.parkProfileUrl = parkProfileUrl;
    }

    public String getName() {
        return name;
    }

    public String getWebsite() {
        return website;
    }

    public String getParkProfileUrl() {
        return parkProfileUrl;
    }

    public boolean hasWebsite() {
        return website != null && !website.isBlank();
    }

    @Override
    public String toString() {
        return name + " -> " + website;
    }
}
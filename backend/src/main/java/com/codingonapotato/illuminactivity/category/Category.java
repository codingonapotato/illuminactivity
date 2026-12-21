package com.codingonapotato.illuminactivity.category;

import java.time.Instant;
import java.util.UUID;
import java.util.regex.Pattern;
import org.hibernate.annotations.NaturalId;
import com.codingonapotato.illuminactivity.category.exception.InvalidColourException;
import com.codingonapotato.illuminactivity.category.exception.InvalidNameException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

@Entity 
public class Category {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @NaturalId(mutable = true)
    private String name;
    
    private String colour;

    @Column(name = "deleted_at")
    private Instant deletedAt;

    public static final int MIN_NAME_LENGTH = 5;
    public static final int MAX_NAME_LENGTH = 50;
    public static final String COLOUR_FORMAT_PATTERN = "#[A-Fa-f0-9]{6}";

    protected Category() {}

    public Category(String name, String colour) {
        validateInput(name, colour);
        this.name = name;
        this.colour = colour;
        this.deletedAt = null;
    }

    public UUID getId() {
        return this.id;
    }

    public String getName() {
        return this.name;
    }

    public void setName(String newName) {
        validateName(newName);
        this.name = newName;
    }

    public String getColour() {
        return this.colour;
    }
    
    public void setColour(String nextColour) {
        validateColour(nextColour);
        this.colour = nextColour;
    }

    public Instant getDeletedAt() {
        return this.deletedAt;
    }

    public void setDeletedAt(Instant time) {
        this.deletedAt = time;
    }

    private static void validateName(String name) {
        if (name.length() > MAX_NAME_LENGTH || name.length() < MIN_NAME_LENGTH)
            throw new InvalidNameException();
    }

    private static void validateColour(String colour) {
        if (!Pattern.matches(COLOUR_FORMAT_PATTERN, colour))
            throw new InvalidColourException();
    }

    public static void validateInput(String name, String colour) {
        validateName(name);
        validateColour(colour);
    }
}
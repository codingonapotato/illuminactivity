package com.codingonapotato.illuminactivity.application;

import java.util.Objects;
import java.util.UUID;
import org.hibernate.annotations.NaturalId;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

@Entity 
public class Application {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @NaturalId
    private String path;

    @Column(name = "product_name")
    private String productName;
    
    private Boolean tracked;
    
    protected Application() {}

    public Application(String path, String productName, Boolean tracked) {
        this.path = path;
        this.productName = productName;
        this.tracked = tracked;
    }

    public UUID getId() {
        return this.id;
    }
    
    public String getPath() {
        return this.path;
    }

    public String getProductName() {
        return this.productName;
    }

    public Boolean getTracked() {
        return this.tracked;
    }

    public void setTracked(Boolean tracked) {
        this.tracked = tracked;
    }

    /**
     * Two applications are equal when they have the same path, the natural key of an application. This holds for
     * persisted, detached, and transient instances alike, so a freshly detected process can be compared with a
     * previously loaded application
     */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Application that = (Application) o;
        return Objects.equals(path, that.path);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(path);
    }
}

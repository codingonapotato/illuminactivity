package com.codingonapotato.illuminactivity.application;

import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.NaturalId;
import com.codingonapotato.illuminactivity.category.Category;
import com.codingonapotato.illuminactivity.category.exception.InactiveCategoryException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "ApplicationHasCategory")
public class ApplicationHasCategory {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @NaturalId
    @ManyToOne(optional = false)
    @JoinColumn(name = "application_id")
    private Application application;

    @NaturalId
    @ManyToOne(optional = false)
    @JoinColumn(name = "category_id")
    private Category category;

    @Column(name="deleted_at")
    private Instant deletedAt;

    protected ApplicationHasCategory() {}

    public ApplicationHasCategory(Application application, Category category) {
        this.application = application;
        this.category = category;
        this.deletedAt = null;
    }

    public UUID getId() {
        return id;
    }

    public Application getApplication() {
        return application; 
    }

    public Category getCategory() { 
        return category; 
    }

    public Instant getDeletedAt() {
        return deletedAt;
    }

    public void setDeletedAt(Instant time) {
        deletedAt = time;
    }
    
    public static void validateCategory(Category category) {
        if (category.getDeletedAt() != null)
            throw new InactiveCategoryException(category); 
    }
}

package com.codingonapotato.illuminactivity.usage;

import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.NaturalId;
import com.codingonapotato.illuminactivity.application.ApplicationHasCategory;
import com.codingonapotato.illuminactivity.usage.exception.UsageDateTimeException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity 
@Table(
    name="ApplicationCategoryUsage"
)
public class Usage {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @NaturalId(mutable = true)
    @ManyToOne(optional = false)
    @JoinColumn(name = "application_category_id")
    private ApplicationHasCategory applicationCategory;

    @NaturalId(mutable = true)
    @Column(name = "start_time")
    private Instant startTime;

    @Column(name = "end_time", nullable = false)
    private Instant endTime;

    protected Usage() {}

    public Usage(ApplicationHasCategory applicationHasCategory, Instant startTime, Instant endTime) {
        validateEndTimeIsEqualOrAfterStartTime(startTime, endTime);
        this.applicationCategory = applicationHasCategory;
        this.startTime = startTime;
        this.endTime = endTime;
    }

    public UUID getId() {
        return id;
    }

    public ApplicationHasCategory getApplicationCategory() {
        return this.applicationCategory;
    }

    public void setApplicationCategory(ApplicationHasCategory applicationCategory) {
        this.applicationCategory = applicationCategory;
    }

    public Instant getStartTime() {
        return this.startTime;
    }

    public Instant getEndTime() {
        return this.endTime;
    }
    
    /**
     * Set the start and end time together so that the range is validated as a whole
     * @param startTime
     * @param endTime
     * @throws UsageDateTimeException if startTime is after endTime
     */
    public void setTimeRange(Instant startTime, Instant endTime) {
        validateEndTimeIsEqualOrAfterStartTime(startTime, endTime);
        this.startTime = startTime;
        this.endTime = endTime;
    }

    public static void validateEndTimeIsEqualOrAfterStartTime(Instant startTime, Instant endTime) {
        if (startTime.isAfter(endTime))
            throw new UsageDateTimeException();
    }
}

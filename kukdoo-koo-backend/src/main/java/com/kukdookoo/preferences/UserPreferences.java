package com.kukdookoo.preferences;

import com.kukdookoo.task.Priority;
import com.kukdookoo.user.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

@Entity
@Table(name = "user_preferences")
@EntityListeners(AuditingEntityListener.class)
public class UserPreferences {

    @Id
    @Column(name = "user_id")
    private Long userId;

    @MapsId
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    private User user;

    @Column(nullable = false, length = 64)
    private String timezone;

    @Column(name = "briefing_enabled", nullable = false)
    private boolean briefingEnabled = true;

    @Column(name = "briefing_time", nullable = false, length = 5)
    private String briefingTime = "08:00";

    @Column(name = "briefing_days", nullable = false)
    private int briefingDays = 3;

    @Column(name = "briefing_include_inbox", nullable = false)
    private boolean briefingIncludeInbox = true;

    @Enumerated(EnumType.STRING)
    @Column(name = "default_priority", nullable = false, length = 10)
    private Priority defaultPriority = Priority.MEDIUM;

    @Column(name = "followup_enabled", nullable = false)
    private boolean followupEnabled = true;

    @Column(name = "followup_grace_minutes", nullable = false)
    private int followupGraceMinutes = 15;

    @Enumerated(EnumType.STRING)
    @Column(name = "date_only_policy", nullable = false, length = 20)
    private DateOnlyPolicy dateOnlyPolicy = DateOnlyPolicy.CARRY_FORWARD;

    @Column(name = "postpone_threshold", nullable = false)
    private int postponeThreshold = 3;

    @Column(name = "push_enabled", nullable = false)
    private boolean pushEnabled = true;

    @Column(name = "quiet_hours_start", length = 5)
    private String quietHoursStart;

    @Column(name = "quiet_hours_end", length = 5)
    private String quietHoursEnd;

    @Column(name = "speech_language", nullable = false, length = 20)
    private String speechLanguage = "en-IN";

    @Version
    private int version;

    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected UserPreferences() {}

    public UserPreferences(User user, String timezone) {
        this.user = user;
        this.timezone = timezone;
    }

    public Long getUserId() { return userId; }
    public String getTimezone() { return timezone; }
    public boolean isBriefingEnabled() { return briefingEnabled; }
    public String getBriefingTime() { return briefingTime; }
    public int getBriefingDays() { return briefingDays; }
    public boolean isBriefingIncludeInbox() { return briefingIncludeInbox; }
    public Priority getDefaultPriority() { return defaultPriority; }
    public boolean isFollowupEnabled() { return followupEnabled; }
    public int getFollowupGraceMinutes() { return followupGraceMinutes; }
    public DateOnlyPolicy getDateOnlyPolicy() { return dateOnlyPolicy; }
    public int getPostponeThreshold() { return postponeThreshold; }
    public boolean isPushEnabled() { return pushEnabled; }
    public String getQuietHoursStart() { return quietHoursStart; }
    public String getQuietHoursEnd() { return quietHoursEnd; }
    public String getSpeechLanguage() { return speechLanguage; }
    public int getVersion() { return version; }
}

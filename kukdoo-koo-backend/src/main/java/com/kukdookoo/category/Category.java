package com.kukdookoo.category;

import com.kukdookoo.common.persistence.AuditedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.util.UUID;

@Entity
@Table(name = "task_categories")
public class Category extends AuditedEntity {

    public static final String DEFAULT_COLOR = "#64748B";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "public_id", nullable = false, updatable = false, length = 36)
    private String publicId;

    @Column(name = "user_id", nullable = false, updatable = false)
    private long userId;

    @Column(nullable = false, length = 60)
    private String name;

    @Column(nullable = false, length = 7)
    private String color;

    @Version
    private int version;

    protected Category() {}

    public Category(long userId, String name, String color) {
        this.publicId = UUID.randomUUID().toString();
        this.userId = userId;
        this.name = name;
        this.color = color;
    }

    public void setName(String name) { this.name = name; }
    public void setColor(String color) { this.color = color; }

    public Long getId() { return id; }
    public String getPublicId() { return publicId; }
    public String getName() { return name; }
    public String getColor() { return color; }
}

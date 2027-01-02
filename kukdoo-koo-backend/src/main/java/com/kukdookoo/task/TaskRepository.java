package com.kukdookoo.task;

import com.kukdookoo.category.Category;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface TaskRepository extends JpaRepository<Task, Long>, JpaSpecificationExecutor<Task> {

    @Override
    @EntityGraph(attributePaths = "category")
    Page<Task> findAll(Specification<Task> spec, Pageable pageable);

    /** Includes tombstones, so callers can tell "deleted" from "never existed". */
    Optional<Task> findByPublicId(String publicId);

    Optional<Task> findByPublicIdAndUserIdAndDeletedAtIsNull(String publicId, long userId);

    /** Explicit rather than relying on the foreign key, so version and updated_at move for offline sync. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update Task t set t.category = null, t.version = t.version + 1, t.updatedAt = :now where t.category = :category")
    void clearCategory(Category category, Instant now);

    @Query("""
            select t.category.id as categoryId, count(t) as total from Task t
            where t.userId = :userId and t.deletedAt is null and t.status = :status and t.category is not null
            group by t.category.id""")
    List<CategoryCount> countByCategory(long userId, TaskStatus status);

    interface CategoryCount {
        Long getCategoryId();
        long getTotal();
    }
}

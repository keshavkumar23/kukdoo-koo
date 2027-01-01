package com.kukdookoo.history;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface TaskHistoryRepository extends JpaRepository<TaskHistory, Long> {

    @Query("""
            select h from TaskHistory h
            where h.userId = :userId and h.taskId = (select t.id from Task t where t.publicId = :taskId)
            order by h.id""")
    List<TaskHistory> findTimeline(long userId, String taskId);
}

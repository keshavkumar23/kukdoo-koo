package com.kukdookoo.category;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface CategoryRepository extends JpaRepository<Category, Long> {

    @Query("select c from Category c where c.userId = :userId order by upper(c.name)")
    List<Category> findAllOf(long userId);

    Optional<Category> findByPublicIdAndUserId(String publicId, long userId);

    Optional<Category> findByUserIdAndNameIgnoreCase(long userId, String name);
}

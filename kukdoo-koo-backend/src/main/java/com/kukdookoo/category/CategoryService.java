package com.kukdookoo.category;

import com.kukdookoo.common.error.ConflictException;
import com.kukdookoo.common.error.NotFoundException;
import com.kukdookoo.task.TaskRepository;
import com.kukdookoo.task.TaskStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Clock;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class CategoryService {

    private static final String COLOR = "#[0-9A-Fa-f]{6}";
    private static final String COLOR_MESSAGE = "must be a colour like #2F6FED";

    private final CategoryRepository categories;
    private final TaskRepository tasks;
    private final Clock clock;

    public CategoryService(CategoryRepository categories, TaskRepository tasks, Clock clock) {
        this.categories = categories;
        this.tasks = tasks;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<CategoryDto> list(long userId) {
        var pending = tasks.countByCategory(userId, TaskStatus.PENDING).stream()
                .collect(Collectors.toMap(c -> c.getCategoryId(), c -> c.getTotal()));
        return categories.findAllOf(userId).stream()
                .map(c -> CategoryDto.of(c, pending.getOrDefault(c.getId(), 0L)))
                .toList();
    }

    public CategoryDto create(long userId, CreateCategory req) {
        var name = req.name().strip();
        requireFreeName(userId, name, null);
        var color = req.color() != null ? req.color() : Category.DEFAULT_COLOR;
        return CategoryDto.of(categories.saveAndFlush(new Category(userId, name, color)), 0);
    }

    public CategoryDto update(long userId, UUID id, UpdateCategory req) {
        var category = load(userId, id);
        if (req.name() != null) {
            var name = req.name().strip();
            if (name.isEmpty()) {
                throw new IllegalArgumentException("A category needs a name.");
            }
            requireFreeName(userId, name, category);
            category.setName(name);
        }
        if (req.color() != null) {
            category.setColor(req.color());
        }
        categories.saveAndFlush(category);
        return list(userId).stream().filter(c -> c.id().equals(id.toString())).findFirst().orElseThrow();
    }

    /** Its tasks are kept and become uncategorised. */
    public void delete(long userId, UUID id) {
        var category = load(userId, id);
        tasks.clearCategory(category, clock.instant());
        categories.deleteById(category.getId());
    }

    private Category load(long userId, UUID id) {
        return categories.findByPublicIdAndUserId(id.toString(), userId)
                .orElseThrow(() -> new NotFoundException("Category not found"));
    }

    private void requireFreeName(long userId, String name, Category self) {
        categories.findByUserIdAndNameIgnoreCase(userId, name)
                .filter(other -> self == null || !other.getId().equals(self.getId()))
                .ifPresent(other -> {
                    throw new ConflictException("You already have a category called \"%s\".".formatted(other.getName()));
                });
    }

    public record CreateCategory(
            @NotBlank @Size(max = 60) String name,
            @Pattern(regexp = COLOR, message = COLOR_MESSAGE) String color) {}

    public record UpdateCategory(
            @Size(max = 60) String name,
            @Pattern(regexp = COLOR, message = COLOR_MESSAGE) String color) {}

    public record CategoryDto(String id, String name, String color, long pendingTasks) {
        static CategoryDto of(Category c, long pendingTasks) {
            return new CategoryDto(c.getPublicId(), c.getName(), c.getColor(), pendingTasks);
        }
    }
}

package com.kukdookoo.category;

import com.kukdookoo.category.CategoryService.CategoryDto;
import com.kukdookoo.category.CategoryService.CreateCategory;
import com.kukdookoo.category.CategoryService.UpdateCategory;
import com.kukdookoo.user.AppUserPrincipal;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/categories")
public class CategoryController {

    private final CategoryService service;

    public CategoryController(CategoryService service) {
        this.service = service;
    }

    @GetMapping
    List<CategoryDto> list(@AuthenticationPrincipal AppUserPrincipal me) {
        return service.list(me.getUserId());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    CategoryDto create(@AuthenticationPrincipal AppUserPrincipal me, @Valid @RequestBody CreateCategory body) {
        return service.create(me.getUserId(), body);
    }

    @PatchMapping("/{id}")
    CategoryDto update(@AuthenticationPrincipal AppUserPrincipal me, @PathVariable UUID id,
            @Valid @RequestBody UpdateCategory body) {
        return service.update(me.getUserId(), id, body);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@AuthenticationPrincipal AppUserPrincipal me, @PathVariable UUID id) {
        service.delete(me.getUserId(), id);
    }
}

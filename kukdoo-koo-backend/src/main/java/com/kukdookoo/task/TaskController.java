package com.kukdookoo.task;

import com.kukdookoo.task.TaskDtos.CreateTask;
import com.kukdookoo.task.TaskDtos.Reason;
import com.kukdookoo.task.TaskDtos.Reschedule;
import com.kukdookoo.task.TaskDtos.TaskDto;
import com.kukdookoo.task.TaskDtos.TaskPage;
import com.kukdookoo.task.TaskDtos.UpdateTask;
import com.kukdookoo.user.AppUserPrincipal;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.Locale;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/tasks")
public class TaskController {

    private final TaskService service;
    private final TaskQueryService queries;

    public TaskController(TaskService service, TaskQueryService queries) {
        this.service = service;
        this.queries = queries;
    }

    @GetMapping
    TaskPage list(@AuthenticationPrincipal AppUserPrincipal me,
            @RequestParam(defaultValue = "all") String view,
            TaskFilter filter,
            @RequestParam(required = false) TaskSort sort,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "25") @Min(1) @Max(100) int size) {
        return queries.find(me.getUserId(), parseView(view), filter, sort, page, size);
    }

    @GetMapping("/{id}")
    TaskDto get(@AuthenticationPrincipal AppUserPrincipal me, @PathVariable UUID id) {
        return service.get(me.getUserId(), id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    TaskDto create(@AuthenticationPrincipal AppUserPrincipal me, @Valid @RequestBody CreateTask body) {
        return service.create(me.getUserId(), body);
    }

    @PatchMapping("/{id}")
    TaskDto update(@AuthenticationPrincipal AppUserPrincipal me, @PathVariable UUID id,
            @RequestHeader(name = "If-Match", required = false) String ifMatch,
            @Valid @RequestBody UpdateTask body) {
        return service.update(me.getUserId(), id, parseVersion(ifMatch), body);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@AuthenticationPrincipal AppUserPrincipal me, @PathVariable UUID id) {
        service.delete(me.getUserId(), id);
    }

    @PostMapping("/{id}/complete")
    TaskDto complete(@AuthenticationPrincipal AppUserPrincipal me, @PathVariable UUID id) {
        return service.complete(me.getUserId(), id);
    }

    @PostMapping("/{id}/not-required")
    TaskDto notRequired(@AuthenticationPrincipal AppUserPrincipal me, @PathVariable UUID id,
            @Valid @RequestBody(required = false) Reason body) {
        return service.markNotRequired(me.getUserId(), id, body == null ? null : body.reason());
    }

    @PostMapping("/{id}/cancel")
    TaskDto cancel(@AuthenticationPrincipal AppUserPrincipal me, @PathVariable UUID id,
            @Valid @RequestBody(required = false) Reason body) {
        return service.cancel(me.getUserId(), id, body == null ? null : body.reason());
    }

    @PostMapping("/{id}/reschedule")
    TaskDto reschedule(@AuthenticationPrincipal AppUserPrincipal me, @PathVariable UUID id,
            @Valid @RequestBody Reschedule body) {
        return service.reschedule(me.getUserId(), id, body);
    }

    @PostMapping("/{id}/reopen")
    TaskDto reopen(@AuthenticationPrincipal AppUserPrincipal me, @PathVariable UUID id) {
        return service.reopen(me.getUserId(), id);
    }

    @PostMapping("/{id}/duplicate")
    @ResponseStatus(HttpStatus.CREATED)
    TaskDto duplicate(@AuthenticationPrincipal AppUserPrincipal me, @PathVariable UUID id) {
        return service.duplicate(me.getUserId(), id);
    }

    private static TaskView parseView(String view) {
        try {
            return TaskView.valueOf(view.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Unknown view.");
        }
    }

    private static Integer parseVersion(String ifMatch) {
        if (ifMatch == null) {
            return null;
        }
        try {
            return Integer.valueOf(ifMatch.replace("\"", "").strip());
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("If-Match must be the task's version number.");
        }
    }
}

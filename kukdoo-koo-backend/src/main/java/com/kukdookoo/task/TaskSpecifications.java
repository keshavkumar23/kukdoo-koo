package com.kukdookoo.task;

import com.kukdookoo.preferences.DateOnlyPolicy;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Order;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.hibernate.query.criteria.HibernateCriteriaBuilder;
import org.springframework.data.jpa.domain.Specification;

/** Query building blocks for task lists. Mirrors {@link TaskRules}. */
final class TaskSpecifications {

    private TaskSpecifications() {}

    static Specification<Task> ownedBy(long userId) {
        return (root, query, cb) -> cb.and(cb.equal(root.get("userId"), userId), cb.isNull(root.get("deletedAt")));
    }

    static Specification<Task> notInbox() {
        return (root, query, cb) -> cb.notEqual(root.get("status"), TaskStatus.INBOX);
    }

    static Specification<Task> hasStatus(TaskStatus status) {
        return (root, query, cb) -> cb.equal(root.get("status"), status);
    }

    static Specification<Task> inView(TaskView view, TaskContext ctx) {
        return (root, query, cb) -> {
            var pending = cb.equal(root.get("status"), TaskStatus.PENDING);
            var date = root.<java.time.LocalDate>get("scheduledDate");
            var today = ctx.today();
            return switch (view) {
                case ALL -> cb.conjunction();
                case INBOX -> cb.equal(root.get("status"), TaskStatus.INBOX);
                case COMPLETED -> cb.equal(root.get("status"), TaskStatus.COMPLETED);
                case TODAY -> cb.and(pending, cb.or(cb.equal(date, today), carriedForward(root, cb, ctx)));
                case TOMORROW -> cb.and(pending, cb.equal(date, today.plusDays(1)));
                case UPCOMING -> cb.and(pending, cb.greaterThan(date, today));
                case OVERDUE -> cb.and(pending, overdue(root, cb, ctx));
                case ATTENTION -> cb.and(pending, cb.or(late(root, cb, ctx), neglected(root, cb, ctx)));
                case ATTENTION_OTHER -> cb.and(pending, neglected(root, cb, ctx),
                        // Not cb.not(late): with a null due time that is "unknown" in SQL, not true.
                        cb.or(cb.isNull(date), cb.greaterThan(date, today), cb.and(
                                cb.equal(date, today),
                                cb.or(cb.isNull(root.get("dueAt")), cb.greaterThanOrEqualTo(root.get("dueAt"), ctx.now())))));
            };
        };
    }

    static Specification<Task> matching(TaskFilter f) {
        return (root, query, cb) -> {
            List<Predicate> all = new ArrayList<>();
            if (f.q() != null && !f.q().isBlank()) {
                var like = "%" + escapeLike(f.q().strip().toUpperCase(Locale.ROOT)) + "%";
                all.add(cb.or(
                        cb.like(cb.upper(root.get("title")), like, '\\'),
                        cb.like(upperText(root, cb, "description"), like, '\\'),
                        cb.like(upperText(root, cb, "notes"), like, '\\')));
            }
            if (notEmpty(f.priority())) {
                all.add(root.get("priority").in(f.priority()));
            }
            if (notEmpty(f.status())) {
                all.add(root.get("status").in(f.status()));
            }
            if (notEmpty(f.categoryId())) {
                all.add(root.join("category", JoinType.LEFT).get("publicId")
                        .in(f.categoryId().stream().map(UUID::toString).toList()));
            }
            if (f.from() != null) {
                all.add(cb.greaterThanOrEqualTo(root.get("scheduledDate"), f.from()));
            }
            if (f.to() != null) {
                all.add(cb.lessThanOrEqualTo(root.get("scheduledDate"), f.to()));
            }
            return cb.and(all.toArray(Predicate[]::new));
        };
    }

    static Specification<Task> sortedBy(TaskSort sort) {
        return (root, query, cb) -> {
            if (query.getResultType() != Long.class && query.getResultType() != long.class) { // not the count query
                query.orderBy(orders(sort, root, cb));
            }
            return cb.conjunction();
        };
    }

    /** Oracle sorts nulls last in ascending order: undated tasks go last, all-day tasks after timed ones. */
    private static List<Order> orders(TaskSort sort, Root<Task> root, CriteriaBuilder cb) {
        var date = cb.asc(root.get("scheduledDate"));
        var time = cb.asc(root.get("scheduledTime"));
        var priority = cb.asc(priorityRank(root, cb));
        var id = cb.asc(root.get("id"));
        return switch (sort) {
            case SCHEDULE -> List.of(date, time, priority, id);
            case PRIORITY -> List.of(priority, date, time, id);
            case TITLE -> List.of(cb.asc(cb.upper(root.get("title"))), id);
            case NEWEST -> List.of(cb.desc(root.get("createdAt")), cb.desc(root.get("id")));
            case RECENTLY_COMPLETED -> List.of(cb.desc(root.get("completedAt")), cb.desc(root.get("id")));
        };
    }

    private static Expression<Integer> priorityRank(Root<Task> root, CriteriaBuilder cb) {
        return cb.<Integer>selectCase()
                .when(cb.equal(root.get("priority"), Priority.CRITICAL), 0)
                .when(cb.equal(root.get("priority"), Priority.HIGH), 1)
                .when(cb.equal(root.get("priority"), Priority.MEDIUM), 2)
                .when(cb.equal(root.get("priority"), Priority.LOW), 3)
                .otherwise(4);
    }

    private static Predicate late(Root<Task> root, CriteriaBuilder cb, TaskContext ctx) {
        return cb.or(overdue(root, cb, ctx), carriedForward(root, cb, ctx));
    }

    /** Postponed again and again, or important but never given a date. */
    private static Predicate neglected(Root<Task> root, CriteriaBuilder cb, TaskContext ctx) {
        return cb.or(
                cb.ge(root.<Integer>get("postponeCount"), ctx.postponeThreshold()),
                cb.and(cb.isNull(root.get("scheduledDate")), root.get("priority").in(Priority.HIGH, Priority.CRITICAL)));
    }

    private static Predicate overdue(Root<Task> root, CriteriaBuilder cb, TaskContext ctx) {
        var timed = cb.lessThan(root.get("dueAt"), ctx.now());
        return ctx.dateOnlyPolicy() == DateOnlyPolicy.END_OF_DAY ? cb.or(timed, pastDateOnly(root, cb, ctx)) : timed;
    }

    private static Predicate carriedForward(Root<Task> root, CriteriaBuilder cb, TaskContext ctx) {
        return ctx.dateOnlyPolicy() == DateOnlyPolicy.CARRY_FORWARD ? pastDateOnly(root, cb, ctx) : cb.disjunction();
    }

    private static Predicate pastDateOnly(Root<Task> root, CriteriaBuilder cb, TaskContext ctx) {
        return cb.and(cb.isNull(root.get("scheduledTime")), cb.lessThan(root.get("scheduledDate"), ctx.today()));
    }

    /** Oracle can upper-case and LIKE a CLOB directly; Hibernate's typed upper() refuses to, hence raw SQL. */
    private static Expression<String> upperText(Root<Task> root, CriteriaBuilder cb, String attribute) {
        return ((HibernateCriteriaBuilder) cb).sql("upper(?)", String.class, root.get(attribute));
    }

    private static boolean notEmpty(List<?> list) {
        return list != null && !list.isEmpty();
    }

    private static String escapeLike(String s) {
        return s.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}

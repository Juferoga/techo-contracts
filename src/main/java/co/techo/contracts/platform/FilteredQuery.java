package co.techo.contracts.platform;

import co.techo.commons.paging.Page;
import co.techo.commons.paging.PageRequest;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import jakarta.persistence.TypedQuery;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class FilteredQuery {

    private final String from;
    private final List<String> conditions = new ArrayList<>();
    private final Map<String, Object> parameters = new LinkedHashMap<>();

    public FilteredQuery(String from) {
        this.from = from;
    }

    public FilteredQuery where(String condition, String parameter, Optional<?> value) {
        value.ifPresent(present -> {
            conditions.add(condition);
            parameters.put(parameter, present);
        });
        return this;
    }

    public <T> Page<T> page(
            EntityManager entityManager, Class<T> type, String selection, String orderBy, PageRequest request) {
        String body = from + (conditions.isEmpty() ? "" : " where " + String.join(" and ", conditions));
        TypedQuery<T> query = entityManager.createQuery(selection + " " + body + " order by " + orderBy, type);
        TypedQuery<Long> count = entityManager.createQuery("select count(*) " + body, Long.class);
        bind(query);
        bind(count);
        List<T> items = query
                .setFirstResult((int) Math.min(request.offset(), Integer.MAX_VALUE))
                .setMaxResults(request.size())
                .getResultList();
        return Page.of(items, request, count.getSingleResult());
    }

    private void bind(Query query) {
        parameters.forEach(query::setParameter);
    }
}

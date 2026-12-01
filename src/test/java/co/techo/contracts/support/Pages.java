package co.techo.contracts.support;

import co.techo.commons.paging.Page;
import co.techo.commons.paging.PageRequest;
import java.util.List;
import java.util.Optional;

final class Pages {

    private Pages() {
    }

    static <T> Page<T> slice(List<T> all, PageRequest request) {
        List<T> items = all.stream().skip(request.offset()).limit(request.size()).toList();
        return Page.of(items, request, all.size());
    }

    static <T> boolean matches(Optional<T> expected, T actual) {
        return expected.map(actual::equals).orElse(true);
    }
}

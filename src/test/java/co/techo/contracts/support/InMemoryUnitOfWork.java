package co.techo.contracts.support;

import co.techo.contracts.platform.UnitOfWork;
import jakarta.annotation.Priority;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Alternative;
import java.util.function.Supplier;

@Alternative
@Priority(1)
@ApplicationScoped
public class InMemoryUnitOfWork implements UnitOfWork {

    private int committed;
    private boolean open;

    @Override
    public synchronized <T> T execute(Supplier<T> work) {
        boolean nested = open;
        open = true;
        try {
            T result = work.get();
            committed++;
            return result;
        } finally {
            open = nested;
        }
    }

    public synchronized boolean isOpen() {
        return open;
    }

    public synchronized int committed() {
        return committed;
    }
}

package co.techo.contracts.platform;

import io.quarkus.narayana.jta.QuarkusTransaction;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.function.Supplier;

@ApplicationScoped
public class JtaUnitOfWork implements UnitOfWork {

    @Override
    public <T> T execute(Supplier<T> work) {
        try {
            return QuarkusTransaction.requiringNew().call(work::get);
        } catch (RuntimeException failure) {
            throw PersistenceFailures.translate(failure);
        }
    }
}

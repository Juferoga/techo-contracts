package co.techo.contracts.outbox.publisher;

public class UnroutableEventException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public UnroutableEventException(String message) {
        super(message);
    }
}

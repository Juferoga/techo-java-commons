package co.techo.commons.events;

@FunctionalInterface
public interface EventPublisher {

    void publish(EventEnvelope<?> event);
}

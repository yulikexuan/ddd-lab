//: guru.ddd.identityaccess.port.adapter.messaging.SpringEventPublisher.java

package guru.ddd.identityaccess.port.adapter.messaging;


import guru.ddd.identityaccess.application.EventPublisher;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.jmolecules.event.types.DomainEvent;
import org.jspecify.annotations.NullMarked;
import org.springframework.context.ApplicationEventPublisher;


@NullMarked
@RequiredArgsConstructor
public final class SpringEventPublisher implements EventPublisher {

    @NonNull
    private final ApplicationEventPublisher appEventPublisher;

    @Override
    public void publish(@NonNull DomainEvent event) {
        appEventPublisher.publishEvent(event);
    }

}

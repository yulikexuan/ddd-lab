//: guru.ddd.identityaccess.application.EventPublisher.java

package guru.ddd.identityaccess.application;


import org.jmolecules.architecture.hexagonal.SecondaryPort;
import org.jmolecules.event.types.DomainEvent;


@SecondaryPort
public interface EventPublisher {

    void publish(DomainEvent event);

}

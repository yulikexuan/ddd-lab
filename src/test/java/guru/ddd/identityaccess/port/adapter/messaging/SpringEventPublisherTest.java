//: guru.ddd.identityaccess.port.adapter.messaging.SpringEventPublisherTest.java

package guru.ddd.identityaccess.port.adapter.messaging;


import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.mockito.BDDMockito.then;

import java.time.Instant;
import java.util.UUID;

import guru.ddd.identityaccess.domain.model.identity.TenantId;
import guru.ddd.identityaccess.domain.model.identity.TenantProvisioned;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.DisplayNameGeneration;
import org.junit.jupiter.api.DisplayNameGenerator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;


@ExtendWith(MockitoExtension.class)
@DisplayName("SpringEventPublisher Test - ")
@DisplayNameGeneration(DisplayNameGenerator.ReplaceUnderscores.class)
class SpringEventPublisherTest {

    @Mock
    private ApplicationEventPublisher springPublisher;

    private SpringEventPublisher publisher;

    @BeforeEach
    void setUp() {
        publisher = new SpringEventPublisher(springPublisher);
    }

    @Test
    void publishes_The_Event_Through_Spring() {

        // Given
        TenantProvisioned event = new TenantProvisioned(
                TenantId.of(UUID.randomUUID()), "Acme", Instant.now());

        // When
        publisher.publish(event);

        // Then
        then(springPublisher).should().publishEvent(event);
    }

    @Test
    void rejects_A_Null_Event() {

        // When / Then
        assertThatNullPointerException().isThrownBy(() -> publisher.publish(null));
    }

    @Test
    void constructor_Rejects_A_Null_Spring_Publisher() {

        // When / Then
        assertThatNullPointerException()
                .isThrownBy(() -> new SpringEventPublisher(null));
    }

}

package pl.pk.smarthome.service;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import java.time.Instant;

import org.junit.jupiter.api.Test;
import org.springframework.messaging.MessageDeliveryException;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import pl.pk.smarthome.dto.ClimateReadingDto;

class LiveUpdateServiceTest {

	private final SimpMessagingTemplate template = mock(SimpMessagingTemplate.class);
	private final LiveUpdateService service = new LiveUpdateService(template);

	@Test
	void sendsPayloadToTopic() {
		ClimateReadingDto reading = new ClimateReadingDto(22.4, 54.0, Instant.parse("2026-12-18T12:00:00Z"));

		service.publish(LiveUpdateService.CLIMATE, reading);

		verify(template).convertAndSend(LiveUpdateService.CLIMATE, reading);
	}

	@Test
	void deliveryFailureDoesNotPropagate() {
		doThrow(new MessageDeliveryException("brak brokera")).when(template).convertAndSend(anyString(), any(Object.class));

		assertThatCode(() -> service.publish(LiveUpdateService.HUB, "online")).doesNotThrowAnyException();
	}

}

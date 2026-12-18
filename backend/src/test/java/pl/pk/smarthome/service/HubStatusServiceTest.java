package pl.pk.smarthome.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.time.Instant;

import org.junit.jupiter.api.Test;
import org.springframework.integration.mqtt.event.MqttConnectionFailedEvent;
import org.springframework.integration.mqtt.inbound.MqttPahoMessageDrivenChannelAdapter;
import org.springframework.integration.mqtt.outbound.MqttPahoMessageHandler;
import pl.pk.smarthome.dto.HubStatusDto;
import pl.pk.smarthome.mqtt.message.HubStatusMessage;

class HubStatusServiceTest {

	private final LiveUpdateService liveUpdateService = mock(LiveUpdateService.class);
	private final HubStatusService service = new HubStatusService(liveUpdateService);

	@Test
	void offlineUntilFirstMessage() {
		assertThat(service.getStatus().online()).isFalse();
		assertThat(service.getStatus().since()).isNull();
	}

	@Test
	void onlineThenLastWill() {
		Instant ts = Instant.parse("2026-10-19T12:00:00Z");
		service.handleStatus(new HubStatusMessage("online", ts));
		assertThat(service.getStatus().online()).isTrue();
		assertThat(service.getStatus().since()).isEqualTo(ts);

		service.handleStatus(new HubStatusMessage("offline", null));
		assertThat(service.getStatus().online()).isFalse();
		assertThat(service.getStatus().since()).isAfter(ts);
	}

	@Test
	void unknownStateIsIgnored() {
		service.handleStatus(new HubStatusMessage("online", Instant.now()));
		service.handleStatus(new HubStatusMessage("rebooting", Instant.now()));
		assertThat(service.getStatus().online()).isTrue();
	}

	@Test
	void lostBrokerConnectionMeansHubOffline() {
		service.handleStatus(new HubStatusMessage("online", Instant.parse("2026-12-18T18:00:00Z")));

		service.onBrokerConnectionLost(new MqttConnectionFailedEvent(
				mock(MqttPahoMessageDrivenChannelAdapter.class), new RuntimeException("Utracono połączenie")));

		HubStatusDto status = service.getStatus();
		assertThat(status.online()).isFalse();
		verify(liveUpdateService).publish(LiveUpdateService.HUB, status);
	}

	@Test
	void outboundClientFailureDoesNotChangeStatus() {
		service.handleStatus(new HubStatusMessage("online", Instant.parse("2026-12-18T18:00:00Z")));

		service.onBrokerConnectionLost(new MqttConnectionFailedEvent(
				mock(MqttPahoMessageHandler.class), new RuntimeException("timeout")));

		assertThat(service.getStatus().online()).isTrue();
	}

	@Test
	void lostConnectionWhileOfflineSendsNothing() {
		service.onBrokerConnectionLost(new MqttConnectionFailedEvent(
				mock(MqttPahoMessageDrivenChannelAdapter.class), new RuntimeException("brak brokera")));

		verify(liveUpdateService, never()).publish(eq(LiveUpdateService.HUB), any());
	}

}

package pl.pk.smarthome.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pl.pk.smarthome.entity.DeviceState;
import pl.pk.smarthome.mqtt.CommandDeliveryException;
import pl.pk.smarthome.mqtt.MqttCommandPublisher;
import pl.pk.smarthome.mqtt.message.DeviceCommandMessage;

class HeaterServiceTest {

	private static final DeviceCommandMessage ON = new DeviceCommandMessage(DeviceState.ON);

	private MqttCommandPublisher publisher;
	private HeaterService service;

	@BeforeEach
	void setUp() {
		publisher = mock(MqttCommandPublisher.class);
		service = new HeaterService(publisher);
	}

	@Test
	void heartbeatResendsOnWhileHeating() {
		service.request(DeviceState.ON);
		clearInvocations(publisher);

		service.refreshCommand();
		service.refreshCommand();

		verify(publisher, times(2)).publishCommand(HeaterService.DEVICE_CODE, ON);
	}

	@Test
	void noHeartbeatWhenOff() {
		service.refreshCommand();
		service.request(DeviceState.ON);
		service.request(DeviceState.OFF);
		clearInvocations(publisher);

		service.refreshCommand();

		verify(publisher, never()).publishCommand(any(), any());
	}

	@Test
	void failedOnIsNotKept() {
		doThrow(new CommandDeliveryException(HeaterService.DEVICE_CODE, new RuntimeException("offline")))
				.when(publisher).publishCommand(HeaterService.DEVICE_CODE, ON);

		assertThatCode(() -> service.request(DeviceState.ON)).isInstanceOf(CommandDeliveryException.class);

		// Komenda odrzucona przez REST nie może włączyć grzałki później przez heartbeat.
		assertThat(service.getDemand()).isEqualTo(DeviceState.OFF);
	}

	@Test
	void failedOffStillStopsHeartbeat() {
		service.request(DeviceState.ON);
		doThrow(new CommandDeliveryException(HeaterService.DEVICE_CODE, new RuntimeException("offline")))
				.when(publisher).publishCommand(any(), any());

		assertThatCode(() -> service.request(DeviceState.OFF)).isInstanceOf(CommandDeliveryException.class);
		clearInvocations(publisher);
		service.refreshCommand();

		assertThat(service.getDemand()).isEqualTo(DeviceState.OFF);
		verify(publisher, never()).publishCommand(any(), any());
	}

	@Test
	void heartbeatFailureDoesNotThrow() {
		service.request(DeviceState.ON);
		doThrow(new CommandDeliveryException(HeaterService.DEVICE_CODE, new RuntimeException("offline")))
				.when(publisher).publishCommand(any(), any());

		assertThatCode(service::refreshCommand).doesNotThrowAnyException();
		assertThat(service.getDemand()).isEqualTo(DeviceState.ON);
	}

}

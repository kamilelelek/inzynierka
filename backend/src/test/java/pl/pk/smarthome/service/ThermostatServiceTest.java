package pl.pk.smarthome.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pl.pk.smarthome.config.ThermostatProperties;
import pl.pk.smarthome.dto.ThermostatSettingsDto;
import pl.pk.smarthome.entity.DeviceState;
import pl.pk.smarthome.entity.ThermostatSettings;
import pl.pk.smarthome.mqtt.CommandDeliveryException;
import pl.pk.smarthome.mqtt.MqttCommandPublisher;
import pl.pk.smarthome.mqtt.message.DeviceCommandMessage;
import pl.pk.smarthome.repository.ThermostatSettingsRepository;

class ThermostatServiceTest {

	private static final Instant START = Instant.parse("2026-12-15T12:00:00Z");
	private static final DeviceCommandMessage ON = new DeviceCommandMessage(DeviceState.ON);
	private static final DeviceCommandMessage OFF = new DeviceCommandMessage(DeviceState.OFF);

	private MqttCommandPublisher publisher;
	private HeaterService heaterService;
	private Clock clock;
	private ThermostatSettings settings;
	private LiveUpdateService liveUpdateService;
	private ThermostatService service;

	@BeforeEach
	void setUp() {
		publisher = mock(MqttCommandPublisher.class);
		heaterService = new HeaterService(publisher);
		clock = mock(Clock.class);
		when(clock.instant()).thenReturn(START);

		// Zadana 22 °C, histereza 1 °C: ON poniżej 21,5, OFF powyżej 22,5
		settings = new ThermostatSettings();
		settings.setEnabled(true);
		settings.setTargetTemperature(22.0);
		settings.setHysteresis(1.0);
		ThermostatSettingsRepository repository = mock(ThermostatSettingsRepository.class);
		when(repository.findFirstByOrderByIdAsc()).thenReturn(Optional.of(settings));

		liveUpdateService = mock(LiveUpdateService.class);
		service = new ThermostatService(repository, heaterService,
				new ThermostatProperties(Duration.ofSeconds(40)), clock, liveUpdateService);
	}

	@Test
	void hysteresisSwitchesOnlyOutsideBand() {
		service.onTemperature(21.4);
		assertThat(heaterService.getDemand()).isEqualTo(DeviceState.ON);

		// W paśmie histerezy grzałka grzeje dalej, aż temperatura przekroczy górny próg.
		service.onTemperature(22.0);
		service.onTemperature(22.5);
		assertThat(heaterService.getDemand()).isEqualTo(DeviceState.ON);

		service.onTemperature(22.6);
		assertThat(heaterService.getDemand()).isEqualTo(DeviceState.OFF);

		// Po drodze w dół też bez zmian, aż do dolnego progu.
		service.onTemperature(21.5);
		assertThat(heaterService.getDemand()).isEqualTo(DeviceState.OFF);
	}

	@Test
	void sameDecisionIsNotResent() {
		service.onTemperature(21.0);
		service.onTemperature(20.8);

		// Jedno ON; podtrzymaniem zajmuje się heartbeat.
		verify(publisher).publishCommand(HeaterService.DEVICE_CODE, ON);
	}

	@Test
	void disabledThermostatDoesNotControlHeater() {
		settings.setEnabled(false);

		service.onTemperature(15.0);

		verify(publisher, never()).publishCommand(any(), any());
	}

	@Test
	void disablingThermostatSwitchesHeaterOff() {
		service.onTemperature(21.0);

		service.updateSettings(new ThermostatSettingsDto(false, 22.0, 1.0));

		assertThat(heaterService.getDemand()).isEqualTo(DeviceState.OFF);
		verify(publisher).publishCommand(HeaterService.DEVICE_CODE, OFF);
	}

	@Test
	void newTargetAppliesToLastReading() {
		service.onTemperature(22.0);
		assertThat(heaterService.getDemand()).isEqualTo(DeviceState.OFF);

		service.updateSettings(new ThermostatSettingsDto(true, 24.0, 1.0));

		assertThat(heaterService.getDemand()).isEqualTo(DeviceState.ON);
	}

	@Test
	void staleReadingSwitchesHeaterOff() {
		service.onTemperature(21.0);
		clearInvocations(publisher);

		when(clock.instant()).thenReturn(START.plusSeconds(40));
		service.switchOffOnStaleReading();
		verify(publisher, never()).publishCommand(any(), any());

		when(clock.instant()).thenReturn(START.plusSeconds(41));
		service.switchOffOnStaleReading();
		assertThat(heaterService.getDemand()).isEqualTo(DeviceState.OFF);
		verify(publisher).publishCommand(eq(HeaterService.DEVICE_CODE), eq(OFF));
	}

	@Test
	void staleReadingIsNotUsedForNewSettings() {
		service.onTemperature(20.0);
		service.updateSettings(new ThermostatSettingsDto(false, 22.0, 1.0));
		clearInvocations(publisher);

		when(clock.instant()).thenReturn(START.plusSeconds(120));
		service.updateSettings(new ThermostatSettingsDto(true, 22.0, 1.0));

		verify(publisher, never()).publishCommand(any(), any());
	}

	@Test
	void settingsAreSavedWhenBrokerIsOffline() {
		service.onTemperature(21.0);
		doThrow(new CommandDeliveryException(HeaterService.DEVICE_CODE, new RuntimeException("offline")))
				.when(publisher).publishCommand(any(), any());

		assertThatCode(() -> service.updateSettings(new ThermostatSettingsDto(false, 22.0, 1.0)))
				.doesNotThrowAnyException();
		assertThat(settings.isEnabled()).isFalse();
		// Heartbeat nie podtrzyma już ON, więc hub wyłączy grzałkę sam.
		assertThat(heaterService.getDemand()).isEqualTo(DeviceState.OFF);
	}

	@Test
	void disablingIdleThermostatSendsNothing() {
		service.updateSettings(new ThermostatSettingsDto(false, 22.0, 1.0));

		verify(publisher, never()).publishCommand(any(), any());
	}

	@Test
	void failedOnIsRetriedOnNextReading() {
		doThrow(new CommandDeliveryException(HeaterService.DEVICE_CODE, new RuntimeException("offline")))
				.doNothing()
				.when(publisher).publishCommand(HeaterService.DEVICE_CODE, ON);

		service.onTemperature(21.0);
		assertThat(heaterService.getDemand()).isEqualTo(DeviceState.OFF);

		service.onTemperature(21.0);
		assertThat(heaterService.getDemand()).isEqualTo(DeviceState.ON);
	}

	@Test
	void savedSettingsArePushedToDashboard() {
		ThermostatSettingsDto request = new ThermostatSettingsDto(true, 21.0, 0.5);

		service.updateSettings(request);

		verify(liveUpdateService).publish(LiveUpdateService.THERMOSTAT, request);
	}

}

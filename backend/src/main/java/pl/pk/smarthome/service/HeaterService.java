package pl.pk.smarthome.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import pl.pk.smarthome.entity.DeviceState;
import pl.pk.smarthome.mqtt.CommandDeliveryException;
import pl.pk.smarthome.mqtt.MqttCommandPublisher;
import pl.pk.smarthome.mqtt.message.DeviceCommandMessage;

// Stan, w jakim backend chce mieć grzałkę (termostat albo ręczna komenda), i wysyłanie go do huba.
// Faktyczny stan przekaźnika zna tylko hub (fail-safe może grzałkę zablokować), raportuje go przez heater/state.
@Slf4j
@Service
@RequiredArgsConstructor
public class HeaterService {

	public static final String DEVICE_CODE = "heater";

	private final MqttCommandPublisher commandPublisher;

	// Po starcie backendu OFF: hub i tak wyłącza grzałkę bez heartbeatu.
	private DeviceState demand = DeviceState.OFF;

	public synchronized void request(DeviceState state) {
		// OFF obowiązuje od razu, nawet gdy wysyłka się nie uda: heartbeat milknie i hub sam wyłączy grzałkę.
		if (state == DeviceState.OFF) {
			demand = DeviceState.OFF;
		}
		commandPublisher.publishCommand(DEVICE_CODE, new DeviceCommandMessage(state));
		// ON dopiero po wysłaniu: komenda odrzucona przez REST (503) nie włączy grzałki później przez heartbeat.
		demand = state;
	}

	public synchronized DeviceState getDemand() {
		return demand;
	}

	// Heartbeat dla fail-safe na Pi: grzałka gaśnie, jeśli heater/set nie przyjdzie przez HEATER_COMMAND_TIMEOUT_S.
	// synchronized: OFF wysłany w trakcie odświeżania nie może zostać nadpisany starym ON.
	@Scheduled(fixedDelayString = "${smarthome.heater.command-refresh-ms}")
	public synchronized void refreshCommand() {
		if (demand != DeviceState.ON) {
			return;
		}
		try {
			commandPublisher.publishCommand(DEVICE_CODE, new DeviceCommandMessage(DeviceState.ON));
		} catch (CommandDeliveryException e) {
			// Następna próba za command-refresh-ms; jeśli broker nie wróci, hub sam wyłączy grzałkę.
			log.warn("Heartbeat grzałki nie wysłany: {}", e.getCause().getMessage());
		}
	}

}

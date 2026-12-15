package pl.pk.smarthome.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import pl.pk.smarthome.entity.DeviceState;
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
		// Zapamiętane przed wysłaniem: gdy wysyłka się nie uda, heartbeat ponowi ON.
		demand = state;
		commandPublisher.publishCommand(DEVICE_CODE, new DeviceCommandMessage(state));
	}

	public synchronized DeviceState getDemand() {
		return demand;
	}

}

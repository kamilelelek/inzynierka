package pl.pk.smarthome.service;

import java.time.Instant;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.integration.mqtt.event.MqttConnectionFailedEvent;
import org.springframework.integration.mqtt.inbound.MqttPahoMessageDrivenChannelAdapter;
import org.springframework.stereotype.Service;
import pl.pk.smarthome.dto.HubStatusDto;
import pl.pk.smarthome.mqtt.message.HubStatusMessage;

// Status online/offline huba (retained + LWT), trzymany w pamięci.
// Broker działa na Pi, więc po odłączeniu całego Pi nie ma kto wysłać LWT: wtedy o statusie decyduje
// utrata połączenia z brokerem. Po ponownym połączeniu hub przysyła retained "online".
@Slf4j
@Service
@RequiredArgsConstructor
public class HubStatusService {

	private final LiveUpdateService liveUpdateService;

	// Do pierwszej wiadomości (retained przychodzi zaraz po subskrypcji) hub jest traktowany jako offline.
	private volatile HubStatusDto status = new HubStatusDto(false, null);

	public void handleStatus(HubStatusMessage message) {
		boolean online = "online".equalsIgnoreCase(message.state());
		if (!online && !"offline".equalsIgnoreCase(message.state())) {
			log.warn("Nieznany status huba: {}", message.state());
			return;
		}
		// LWT ("offline") nie ma znacznika czasu, wtedy liczy się czas odbioru.
		Instant since = message.ts() != null ? message.ts() : Instant.now();
		status = new HubStatusDto(online, since);
		log.info("Hub {}", online ? "online" : "offline");

		liveUpdateService.publish(LiveUpdateService.HUB, status);
	}

	// Tylko klient odbierający: nadawca łączy się dopiero przy wysyłce, więc jego błąd nie mówi o stanie huba.
	@EventListener
	public void onBrokerConnectionLost(MqttConnectionFailedEvent event) {
		if (!(event.getSource() instanceof MqttPahoMessageDrivenChannelAdapter) || !status.online()) {
			return;
		}
		status = new HubStatusDto(false, Instant.now());
		log.warn("Utracono połączenie z brokerem MQTT, hub uznany za offline");
		liveUpdateService.publish(LiveUpdateService.HUB, status);
	}

	public HubStatusDto getStatus() {
		return status;
	}

}

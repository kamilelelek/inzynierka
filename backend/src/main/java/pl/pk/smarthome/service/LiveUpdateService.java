package pl.pk.smarthome.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.MessagingException;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

// Push na dashboard przez STOMP. Frontend subskrybuje tematy i dostaje te same DTO co z REST,
// więc po załadowaniu strony nie musi już odpytywać backendu.
@Slf4j
@Service
@RequiredArgsConstructor
public class LiveUpdateService {

	public static final String CLIMATE = "/topic/climate";
	public static final String MOTION = "/topic/motion";
	public static final String DEVICES = "/topic/devices";
	public static final String HUB = "/topic/hub";
	public static final String THERMOSTAT = "/topic/thermostat";

	private final SimpMessagingTemplate messagingTemplate;

	// Dane są już zapisane w bazie, więc błąd wysyłki do przeglądarek tylko logujemy:
	// nie może przerwać obsługi wiadomości MQTT ani zapytania REST.
	public void publish(String destination, Object payload) {
		try {
			messagingTemplate.convertAndSend(destination, payload);
		} catch (MessagingException e) {
			log.warn("Nie udało się wysłać aktualizacji na {}: {}", destination, e.getMessage());
		}
	}

}

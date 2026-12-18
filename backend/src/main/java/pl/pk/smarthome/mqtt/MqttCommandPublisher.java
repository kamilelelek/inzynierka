package pl.pk.smarthome.mqtt;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.integration.mqtt.support.MqttHeaders;
import org.springframework.integration.support.MessageBuilder;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessagingException;
import org.springframework.stereotype.Component;
import pl.pk.smarthome.mqtt.message.DeviceCommandMessage;
import tools.jackson.databind.json.JsonMapper;

// Wysyła komendy do huba (topic .../set, QoS 1 ustawione w MqttConfig)
@Slf4j
@Component
@RequiredArgsConstructor
public class MqttCommandPublisher {

	private final MqttTopics topics;
	private final JsonMapper jsonMapper;
	private final MessageChannel mqttOutboundChannel;

	public void publishCommand(String deviceCode, DeviceCommandMessage command) {
		String topic = topics.deviceSet(deviceCode);
		String payload = jsonMapper.writeValueAsString(command);
		try {
			mqttOutboundChannel.send(MessageBuilder.withPayload(payload)
					.setHeader(MqttHeaders.TOPIC, topic)
					.build());
		} catch (MessagingException e) {
			// Np. brak połączenia z brokerem: wołający decyduje, co dalej (REST zwraca 503, heartbeat loguje).
			throw new CommandDeliveryException(deviceCode, e);
		}
		log.debug("-> {} {}", topic, payload);
	}

}

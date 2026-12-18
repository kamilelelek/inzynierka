package pl.pk.smarthome.mqtt;

import lombok.Getter;

// Komenda nie trafiła do brokera MQTT
@Getter
public class CommandDeliveryException extends RuntimeException {

	private final String deviceCode;

	public CommandDeliveryException(String deviceCode, Throwable cause) {
		super("Nie udało się wysłać komendy do urządzenia " + deviceCode, cause);
		this.deviceCode = deviceCode;
	}

}

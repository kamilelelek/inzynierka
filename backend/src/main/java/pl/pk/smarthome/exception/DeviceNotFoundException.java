package pl.pk.smarthome.exception;

import lombok.Getter;

@Getter
public class DeviceNotFoundException extends RuntimeException {

	private final String deviceCode;

	public DeviceNotFoundException(String deviceCode) {
		super("Nie ma urządzenia " + deviceCode);
		this.deviceCode = deviceCode;
	}

}

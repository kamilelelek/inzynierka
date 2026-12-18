package pl.pk.smarthome.exception;

import lombok.Getter;

// Ręczna komenda dla grzałki, gdy steruje nią termostat
@Getter
public class HeaterUnderThermostatControlException extends RuntimeException {

	private final String deviceCode;

	public HeaterUnderThermostatControlException(String deviceCode) {
		super("Urządzeniem " + deviceCode + " steruje termostat");
		this.deviceCode = deviceCode;
	}

}

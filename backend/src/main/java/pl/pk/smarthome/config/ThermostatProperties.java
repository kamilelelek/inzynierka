package pl.pk.smarthome.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "smarthome.thermostat")
public record ThermostatProperties(
		// Starszy odczyt nie może trzymać włączonej grzałki
		Duration maxReadingAge
) {
}

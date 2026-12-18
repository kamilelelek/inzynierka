package pl.pk.smarthome.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

// Zakres zadanej poniżej progu fail-safe na Pi (35 °C)
public record ThermostatSettingsDto(
		boolean enabled,
		@NotNull @DecimalMin("5.0") @DecimalMax("30.0") Double targetTemperature,
		@NotNull @Positive @DecimalMax("5.0") Double hysteresis
) {
}

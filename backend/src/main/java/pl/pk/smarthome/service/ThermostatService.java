package pl.pk.smarthome.service;

import java.time.Clock;
import java.time.Instant;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import pl.pk.smarthome.dto.ThermostatSettingsDto;
import pl.pk.smarthome.entity.DeviceState;
import pl.pk.smarthome.entity.ThermostatSettings;
import pl.pk.smarthome.repository.ThermostatSettingsRepository;

// Regulacja dwustanowa z histerezą po stronie backendu; Pi tylko wykonuje komendy i pilnuje fail-safe.
@Slf4j
@Service
@RequiredArgsConstructor
public class ThermostatService {

	private final ThermostatSettingsRepository settingsRepository;
	private final HeaterService heaterService;
	private final Clock clock;

	private Double lastTemperature;
	private Instant lastReadingAt;

	public ThermostatSettingsDto getSettings() {
		return toDto(currentSettings());
	}

	public synchronized ThermostatSettingsDto updateSettings(ThermostatSettingsDto request) {
		ThermostatSettings settings = currentSettings();
		boolean wasEnabled = settings.isEnabled();
		settings.setEnabled(request.enabled());
		settings.setTargetTemperature(request.targetTemperature());
		settings.setHysteresis(request.hysteresis());
		settings.setUpdatedAt(clock.instant());
		settingsRepository.save(settings);
		log.info("Termostat: {}, zadana {} °C, histereza {} °C", settings.isEnabled() ? "włączony" : "wyłączony",
				settings.getTargetTemperature(), settings.getHysteresis());

		if (settings.isEnabled() && lastTemperature != null) {
			// Nowe nastawy działają od razu, bez czekania na kolejny odczyt.
			regulate(settings, lastTemperature);
		} else if (wasEnabled && !settings.isEnabled()) {
			// Po wyłączeniu termostatu grzałka nie zostaje włączona bez nadzoru.
			heaterService.request(DeviceState.OFF);
		}
		return toDto(settings);
	}

	// Włączony termostat ma wyłączność na sterowanie grzałką.
	public boolean isEnabled() {
		return currentSettings().isEnabled();
	}

	public synchronized void onTemperature(double temperature) {
		lastTemperature = temperature;
		lastReadingAt = clock.instant();
		ThermostatSettings settings = currentSettings();
		if (settings.isEnabled()) {
			regulate(settings, temperature);
		}
	}

	// Heartbeat dla fail-safe na Pi: grzałka gaśnie, jeśli komenda nie przyjdzie przez HEATER_COMMAND_TIMEOUT_S
	@Scheduled(fixedDelayString = "${smarthome.heater.command-refresh-ms}")
	public void refreshHeaterCommand() {
		// TODO: jeśli grzałka ma być włączona, ponownie wysłać heater/set ON
	}

	// ON poniżej (zadana - h/2), OFF powyżej (zadana + h/2), pomiędzy bez zmian.
	private void regulate(ThermostatSettings settings, double temperature) {
		double halfBand = settings.getHysteresis() / 2;
		DeviceState current = heaterService.getDemand();
		DeviceState target = current;
		if (temperature < settings.getTargetTemperature() - halfBand) {
			target = DeviceState.ON;
		} else if (temperature > settings.getTargetTemperature() + halfBand) {
			target = DeviceState.OFF;
		}
		if (target != current) {
			log.info("Termostat: {} °C, grzałka {}", temperature, target);
			heaterService.request(target);
		}
	}

	private ThermostatSettings currentSettings() {
		return settingsRepository.findFirstByOrderByIdAsc()
				.orElseThrow(() -> new IllegalStateException("Brak nastaw termostatu w bazie"));
	}

	private static ThermostatSettingsDto toDto(ThermostatSettings settings) {
		return new ThermostatSettingsDto(settings.isEnabled(), settings.getTargetTemperature(),
				settings.getHysteresis());
	}

}

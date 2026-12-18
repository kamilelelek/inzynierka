package pl.pk.smarthome.config;

import java.time.Instant;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import pl.pk.smarthome.entity.Device;
import pl.pk.smarthome.entity.DeviceType;
import pl.pk.smarthome.entity.ThermostatSettings;
import pl.pk.smarthome.repository.DeviceRepository;
import pl.pk.smarthome.repository.ThermostatSettingsRepository;

// Tworzy przy starcie brakujące rekordy, których wymaga reszta aplikacji.
@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements ApplicationRunner {

	// Termostat startuje wyłączony: grzałka nie włączy się sama po pierwszym uruchomieniu.
	private static final double DEFAULT_TARGET_TEMPERATURE = 22.0;
	private static final double DEFAULT_HYSTERESIS = 1.0;

	private final DeviceRepository deviceRepository;
	private final ThermostatSettingsRepository thermostatSettingsRepository;

	@Override
	@Transactional
	public void run(ApplicationArguments args) {
		// Kody muszą odpowiadać segmentom topiców na Pi: home/<hub>/led/..., home/<hub>/heater/...
		ensureDevice("led", "Oświetlenie LED", DeviceType.LIGHT);
		ensureDevice("heater", "Grzałka", DeviceType.HEATER);
		ensureThermostatSettings();
	}

	private void ensureDevice(String code, String name, DeviceType type) {
		if (deviceRepository.findByCode(code).isPresent()) {
			return;
		}
		Device device = new Device();
		device.setCode(code);
		device.setName(name);
		device.setType(type);
		deviceRepository.save(device);
		log.info("Dodano urządzenie {} ({})", code, name);
	}

	private void ensureThermostatSettings() {
		if (thermostatSettingsRepository.count() > 0) {
			return;
		}
		ThermostatSettings settings = new ThermostatSettings();
		settings.setEnabled(false);
		settings.setTargetTemperature(DEFAULT_TARGET_TEMPERATURE);
		settings.setHysteresis(DEFAULT_HYSTERESIS);
		settings.setUpdatedAt(Instant.now());
		thermostatSettingsRepository.save(settings);
		log.info("Dodano domyślne nastawy termostatu");
	}

}

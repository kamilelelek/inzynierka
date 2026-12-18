package pl.pk.smarthome.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import pl.pk.smarthome.entity.ThermostatSettings;

public interface ThermostatSettingsRepository extends JpaRepository<ThermostatSettings, Long> {

	// Nastawy są jednym wierszem tworzonym przez DataInitializer
	Optional<ThermostatSettings> findFirstByOrderByIdAsc();

}

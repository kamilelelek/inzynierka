package pl.pk.smarthome.config;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// Wstrzykiwany zegar, żeby w testach dało się przesuwać czas (heartbeat, nieaktualny odczyt)
@Configuration
public class ClockConfig {

	@Bean
	public Clock clock() {
		return Clock.systemUTC();
	}

}

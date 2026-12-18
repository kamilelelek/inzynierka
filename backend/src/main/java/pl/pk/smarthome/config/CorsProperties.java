package pl.pk.smarthome.config;

import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "smarthome.cors")
public record CorsProperties(
		// Adresy frontendu, z których przeglądarka może wołać REST i łączyć się z /ws
		List<String> allowedOrigins
) {
}

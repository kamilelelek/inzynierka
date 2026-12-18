package pl.pk.smarthome.controller;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import pl.pk.smarthome.exception.DeviceNotFoundException;
import pl.pk.smarthome.exception.HeaterUnderThermostatControlException;
import pl.pk.smarthome.exception.InvalidTimeRangeException;
import pl.pk.smarthome.exception.NoClimateReadingException;
import pl.pk.smarthome.mqtt.CommandDeliveryException;

// Jedyne miejsce mapowania wyjątków na statusy HTTP (RFC 9457, application/problem+json).
// Klasa bazowa obsługuje błędy Spring MVC: walidację (@Valid, @Min), nieczytelny JSON, zły typ parametru (400).
@Slf4j
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

	@ExceptionHandler
	public ProblemDetail handle(DeviceNotFoundException e) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND,
				"Nie ma urządzenia o kodzie " + e.getDeviceCode());
		problem.setProperty("deviceCode", e.getDeviceCode());
		return problem;
	}

	@ExceptionHandler
	public ProblemDetail handle(NoClimateReadingException e) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "Hub nie przysłał jeszcze żadnego odczytu");
	}

	@ExceptionHandler
	public ProblemDetail handle(HeaterUnderThermostatControlException e) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
				"Grzałką steruje termostat; aby sterować nią ręcznie, wyłącz termostat");
		problem.setProperty("deviceCode", e.getDeviceCode());
		return problem;
	}

	@ExceptionHandler
	public ProblemDetail handle(InvalidTimeRangeException e) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,
				"Parametr from musi być wcześniejszy niż to");
		problem.setProperty("from", e.getFrom());
		problem.setProperty("to", e.getTo());
		return problem;
	}

	@ExceptionHandler
	public ProblemDetail handle(CommandDeliveryException e) {
		log.warn("{}: {}", e.getMessage(), e.getCause().getMessage());
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE,
				"Brak połączenia z brokerem MQTT, komenda nie została wysłana");
		problem.setProperty("deviceCode", e.getDeviceCode());
		return problem;
	}

}

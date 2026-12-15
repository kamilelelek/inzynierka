package pl.pk.smarthome.exception;

import java.time.Instant;

import lombok.Getter;

@Getter
public class InvalidTimeRangeException extends RuntimeException {

	private final Instant from;
	private final Instant to;

	public InvalidTimeRangeException(Instant from, Instant to) {
		super("Początek zakresu " + from + " jest po jego końcu " + to);
		this.from = from;
		this.to = to;
	}

}

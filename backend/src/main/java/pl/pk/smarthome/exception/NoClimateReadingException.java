package pl.pk.smarthome.exception;

// W bazie nie ma jeszcze żadnego odczytu DHT22
public class NoClimateReadingException extends RuntimeException {

	public NoClimateReadingException() {
		super("Brak odczytów temperatury");
	}

}

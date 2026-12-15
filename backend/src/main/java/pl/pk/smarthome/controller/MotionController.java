package pl.pk.smarthome.controller;

import java.util.List;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import pl.pk.smarthome.dto.MotionEventDto;
import pl.pk.smarthome.service.MotionService;

@RestController
@RequestMapping("/api/motion")
@RequiredArgsConstructor
public class MotionController {

	private static final int MAX_LIMIT = 500;

	private final MotionService motionService;

	@GetMapping("/events")
	public List<MotionEventDto> getRecent(
			@RequestParam(defaultValue = "50") @Min(1) @Max(MAX_LIMIT) int limit) {
		return motionService.getRecent(limit);
	}

}

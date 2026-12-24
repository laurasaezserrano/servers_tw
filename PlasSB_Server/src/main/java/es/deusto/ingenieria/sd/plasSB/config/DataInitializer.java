package es.deusto.ingenieria.sd.plasSB.config;

import java.time.LocalDate;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import es.deusto.ingenieria.sd.plasSB.dao.CapacityRepository;
import es.deusto.ingenieria.sd.plasSB.entity.Capacity;

@Configuration
public class DataInitializer {

	private static final int DAYS = 30;
	private static final double TONS_PER_DAY = 50.0;

	@Bean
	CommandLineRunner initCapacities(CapacityRepository capacityRepository) {
		return args -> {
			LocalDate today = LocalDate.now();
			for (int i = 0; i < DAYS; i++) {
				LocalDate date = today.plusDays(i);
				if (capacityRepository.findByDate(date).isEmpty()) {
					capacityRepository.save(new Capacity(date, TONS_PER_DAY));
				}
			}
		};
	}
}

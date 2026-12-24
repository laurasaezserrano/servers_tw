package es.deusto.ingenieria.sd.ecoembes.config;

import java.time.LocalDate;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import es.deusto.ingenieria.sd.ecoembes.dao.DumpsterRepository;
import es.deusto.ingenieria.sd.ecoembes.dao.EmployeeRepository;
import es.deusto.ingenieria.sd.ecoembes.dao.RecyclingPlantRepository;
import es.deusto.ingenieria.sd.ecoembes.entity.Dumpster;
import es.deusto.ingenieria.sd.ecoembes.entity.Employee;
import es.deusto.ingenieria.sd.ecoembes.entity.FillLevel;
import es.deusto.ingenieria.sd.ecoembes.entity.RecyclingPlant;

/**
 * Loads the initial data of the central database (only the tables that are empty):
 * employees, recycling plants and dumpsters with a short usage history.
 */
@Configuration
public class DataInitializer {

	@Bean
	CommandLineRunner initData(EmployeeRepository employeeRepo, DumpsterRepository dumpsterRepo, RecyclingPlantRepository plantRepo) {
		return args -> {
			if (employeeRepo.count() == 0) {
				employeeRepo.save(new Employee("Laura", "laura@gmail.com", "1234"));
				employeeRepo.save(new Employee("Carmen", "carmen@gmail.com", "1234"));
				employeeRepo.save(new Employee("Zaira", "zaira@gmail.com", "1234"));
				employeeRepo.save(new Employee("Jan", "jan@gmail.com", "1234"));
			}

			// The ids must be 1 (PlasSB) and 2 (ContSocket): RecyclingPlantGatewayFactory chooses the gateway with them
			if (plantRepo.count() == 0) {
				RecyclingPlant plasSB = new RecyclingPlant();
				plasSB.setName("PlasSB Ltd.");
				plasSB.setLocation("Bilbao");
				plasSB.setDate(LocalDate.now());
				plantRepo.save(plasSB);

				RecyclingPlant contSocket = new RecyclingPlant();
				contSocket.setName("ContSocket Ltd.");
				contSocket.setLocation("Vitoria");
				contSocket.setDate(LocalDate.now());
				plantRepo.save(contSocket);
			}

			if (dumpsterRepo.count() == 0) {
				createDumpster(dumpsterRepo, "Gran Via 1, Bilbao", "48001", 10, 1, 2, 3);
				createDumpster(dumpsterRepo, "Calle Mayor 5, Bilbao", "48001", 10, 4, 6, 7);
				createDumpster(dumpsterRepo, "Avenida Sabino Arana 10, Bilbao", "48013", 12, 8, 11, 12);
				createDumpster(dumpsterRepo, "Calle Ledesma 12, Bilbao", "48009", 8, 1, 1, 2);
				createDumpster(dumpsterRepo, "Plaza Moyua 3, Bilbao", "48009", 10, 5, 7, 9);
			}
		};
	}

	// Creates a dumpster whose containers were (two days ago, yesterday, today) the given values
	private void createDumpster(DumpsterRepository repo, String location, String postalCode, int capacity,
			int twoDaysAgo, int yesterday, int today) {
		Dumpster dumpster = new Dumpster(location, postalCode, capacity);
		dumpster.update(LocalDate.now().minusDays(2), twoDaysAgo, FillLevel.fromOccupancy(twoDaysAgo, capacity));
		dumpster.update(LocalDate.now().minusDays(1), yesterday, FillLevel.fromOccupancy(yesterday, capacity));
		dumpster.update(LocalDate.now(), today, FillLevel.fromOccupancy(today, capacity));
		repo.save(dumpster);
	}
}

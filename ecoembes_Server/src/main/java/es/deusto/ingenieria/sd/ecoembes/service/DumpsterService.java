package es.deusto.ingenieria.sd.ecoembes.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import es.deusto.ingenieria.sd.ecoembes.dao.DumpsterRepository;
import es.deusto.ingenieria.sd.ecoembes.dto.DumpsterCreationDTO;
import es.deusto.ingenieria.sd.ecoembes.dto.DumpsterDTO;
import es.deusto.ingenieria.sd.ecoembes.dto.DumpsterUsageDTO;
import es.deusto.ingenieria.sd.ecoembes.entity.Dumpster;
import es.deusto.ingenieria.sd.ecoembes.entity.DumpsterUsage;
import es.deusto.ingenieria.sd.ecoembes.entity.FillLevel;

/**
 * Dumpster management. All the information is stored in the central database (DAO: DumpsterRepository).
 */
@Service
public class DumpsterService {

	private final DumpsterRepository dumpsterRepository;

	public DumpsterService(DumpsterRepository dumpsterRepository) {
		this.dumpsterRepository = dumpsterRepository;
	}

	public List<DumpsterDTO> getAllDumpsters() {
		List<DumpsterDTO> result = new ArrayList<>();
		for (Dumpster dumpster : dumpsterRepository.findAll()) {
			result.add(toDTO(dumpster));
		}
		return result;
	}

	/** Update sent by the dumpster sensor: number of containers and fill level of today. */
	public void updateDumpster(long dumpsterId, FillLevel fillLevel, int numContainers) {
		Dumpster dumpster = dumpsterRepository.findById(dumpsterId).orElseThrow(() ->
				new ResponseStatusException(HttpStatus.NOT_FOUND, "Dumpster not found with ID: " + dumpsterId));

		if (numContainers < 0 || numContainers > dumpster.getCapacity()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid number of containers: " + numContainers
					+ " (the capacity of the dumpster is " + dumpster.getCapacity() + ")");
		}

		dumpster.update(LocalDate.now(), numContainers, fillLevel);
		dumpsterRepository.save(dumpster);
	}

	/** Usage of a dumpster between two dates (both included), or null if the dumpster does not exist. */
	public List<DumpsterUsageDTO> getDumpsterUsage(long id, LocalDate start, LocalDate end) {
		Dumpster dumpster = findDumpster(id);
		if (dumpster == null) {
			return null; // the controller turns this into 404
		}
		List<DumpsterUsageDTO> result = new ArrayList<>();
		for (DumpsterUsage u : dumpster.getUsageBetween(start, end)) {
			result.add(new DumpsterUsageDTO(u.getDate(), u.getContainers(), u.getFillLevel()));
		}
		return result;
	}

	public FillLevel getDumpstersStatus(String postalCode, LocalDate date) {
		FillLevel worstLevel = null;

		for (Dumpster dumpster : dumpsterRepository.findByPostalCode(postalCode.trim())) {
			FillLevel level = dumpster.getFillLevelByDate(date);
			if (level != null && (worstLevel == null || level.ordinal() > worstLevel.ordinal())) {
				worstLevel = level;
			}
		}
		return worstLevel;
	}

	public Dumpster findDumpster(long id) {
		return dumpsterRepository.findById(id).orElse(null);
	}

	/** Creates a new dumpster and stores it in the database. */
	public DumpsterDTO createDumpster(DumpsterCreationDTO dto) {
		if (dto.getLocation() == null || dto.getLocation().isBlank()
				|| dto.getPostalCode() == null || dto.getPostalCode().isBlank()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Location and postal code are required");
		}
		if (dto.getCapacity() <= 0) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Capacity must be greater than 0");
		}
		if (dto.getNumContainers() < 0 || dto.getNumContainers() > dto.getCapacity()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The number of containers must be between 0 and the capacity ("
					+ dto.getCapacity() + ")");
		}

		FillLevel level = dto.getFillLevel() != null
				? dto.getFillLevel()
				: FillLevel.fromOccupancy(dto.getNumContainers(), dto.getCapacity());

		Dumpster dumpster = new Dumpster(dto.getLocation().trim(), dto.getPostalCode().trim(), dto.getCapacity());
		dumpster.update(LocalDate.now(), dto.getNumContainers(), level);
		return toDTO(dumpsterRepository.save(dumpster));
	}

	private DumpsterDTO toDTO(Dumpster dumpster) {
		return new DumpsterDTO(dumpster.getId(), dumpster.getLocation(), dumpster.getPostalCode(),
				dumpster.getCapacity(), dumpster.getContainers(), dumpster.getFillLevel());
	}
}

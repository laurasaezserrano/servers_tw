package es.deusto.ingenieria.sd.ecoembes.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import es.deusto.ingenieria.sd.ecoembes.dao.AssignmentRepository;
import es.deusto.ingenieria.sd.ecoembes.dao.DumpsterRepository;
import es.deusto.ingenieria.sd.ecoembes.dao.RecyclingPlantRepository;
import es.deusto.ingenieria.sd.ecoembes.entity.Assignment;
import es.deusto.ingenieria.sd.ecoembes.entity.Dumpster;
import es.deusto.ingenieria.sd.ecoembes.entity.Employee;
import es.deusto.ingenieria.sd.ecoembes.entity.RecyclingPlant;
import es.deusto.ingenieria.sd.ecoembes.gateway.IRecyclingPlantGateway;
import es.deusto.ingenieria.sd.ecoembes.gateway.RecyclingPlantGatewayFactory;

/**
 * Assignment of dumpsters to recycling plants.
 */
@Service
public class AssignmentService {

	// Simulation: each container weighs 0.1 tons
	private static final float TONS_PER_CONTAINER = 0.1f;

	private final DumpsterRepository dumpsterRepository;
	private final RecyclingPlantRepository plantRepository;
	private final AssignmentRepository assignmentRepository;
	private final RecyclingPlantGatewayFactory gatewayFactory;

	public AssignmentService(DumpsterRepository dumpsterRepository,
			RecyclingPlantRepository plantRepository,
			AssignmentRepository assignmentRepository,
			RecyclingPlantGatewayFactory gatewayFactory) {
		this.dumpsterRepository = dumpsterRepository;
		this.plantRepository = plantRepository;
		this.assignmentRepository = assignmentRepository;
		this.gatewayFactory = gatewayFactory;
	}

	/**
	 * Assigns the dumpsters to the plant for today if the plant has enough capacity for all their containers.
	 * The plant is notified and the assignment (with the employee who made it) is stored in the database.
	 *
	 * @return true when the assignment is done. Otherwise a ResponseStatusException explains the reason
	 *         (404 plant not found, 400 invalid dumpsters, 409 not enough capacity, 502 plant not available).
	 */
	public boolean assignDumpstersToPlant(long plantId, List<Long> dumpsterIds, Employee employee) {
		Optional<RecyclingPlant> plantOpt = plantRepository.findById(plantId);
		if (plantOpt.isEmpty()) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Recycling plant not found with ID: " + plantId);
		}
		if (dumpsterIds == null || dumpsterIds.isEmpty()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "At least one dumpster is required");
		}
		RecyclingPlant plant = plantOpt.get();

		List<Dumpster> selected = new ArrayList<>();
		for (Long id : new LinkedHashSet<>(dumpsterIds)) { // duplicated ids are ignored
			Dumpster dumpster = dumpsterRepository.findById(id).orElseThrow(() ->
					new ResponseStatusException(HttpStatus.BAD_REQUEST, "Dumpster not found with ID: " + id));
			selected.add(dumpster);
		}

		LocalDate today = LocalDate.now();
		Assignment assignment = new Assignment(today, plant, employee, selected);
		float neededTons = assignment.getTotalContainers() * TONS_PER_CONTAINER;

		IRecyclingPlantGateway gateway = gatewayFactory.getRecyclingPlantGateway(plantId);
		try {
			float capacity = gateway.getCapacity(today);
			if (neededTons > capacity) {
				throw new ResponseStatusException(HttpStatus.CONFLICT, "Not enough capacity in " + plant.getName()
						+ ": needed " + String.format("%.2f", neededTons) + " tons, available " + String.format("%.2f", capacity) + " tons");
			}
			gateway.notifyAssignment(selected.size(), assignment.getTotalContainers(), today);
		} catch (IllegalStateException e) {
			throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, e.getMessage());
		}

		assignmentRepository.save(assignment);
		return true;
	}
}

package es.deusto.ingenieria.sd.ecoembes.service;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Service;

import es.deusto.ingenieria.sd.ecoembes.dao.EmployeeRepository;
import es.deusto.ingenieria.sd.ecoembes.entity.Employee;

@Service
public class AuthService {

	private final EmployeeRepository employeeRepository;

	// Server state: token -> logged employee
	private final Map<String, Employee> loggedEmployees = new ConcurrentHashMap<>();

	public AuthService(EmployeeRepository employeeRepository) {
		this.employeeRepository = employeeRepository;
	}

	/** Returns a new token if the credentials are valid, or null otherwise. */
	public String login(String email, String password) {
		Optional<Employee> employee = employeeRepository.findByEmail(email);

		if (employee.isEmpty() || !employee.get().checkPassword(password)) {
			return null;
		}

		String token = generateToken();
		loggedEmployees.put(token, employee.get());
		return token;
	}

	public boolean logout(String token) {
		return token != null && loggedEmployees.remove(token) != null;
	}

	public Optional<Employee> getEmployeeByToken(String token) {
		if (token == null) {
			return Optional.empty();
		}
		return Optional.ofNullable(loggedEmployees.get(token));
	}

	// The token is the timestamp of the login; if two logins happen in the same millisecond it is incremented
	private synchronized String generateToken() {
		long timestamp = System.currentTimeMillis();
		while (loggedEmployees.containsKey(String.valueOf(timestamp))) {
			timestamp++;
		}
		return String.valueOf(timestamp);
	}
}

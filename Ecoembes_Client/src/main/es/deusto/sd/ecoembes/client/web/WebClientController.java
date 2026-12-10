package es.deusto.sd.ecoembes.client.web;

public class WebClientController {
	
	
	private final IEcoembesServiceProxy proxy;
	private String token;

	public WebClientController(IEcoembesServiceProxy proxy) { 
		this.proxy = proxy; 
	}

	@PostMapping("/login")
	public String login(@RequestParam("email") String email,
            @RequestParam("password") String password,
            HttpSession session, RedirectAttributes redirect) {
		String token = proxy.login(email, password);
		if (token == null) {
			redirect.addFlashAttribute("error", "Invalid email or password");
			return REDIRECT_LOGIN;
		}
		session.setAttribute(TOKEN_ATTR, token);
		return "redirect:/dumpsters";
	}
	
	@PostMapping("/logout")
	public String logout(HttpSession session) {
        String token = getToken(session);
        if (token != null) {
            try {
                proxy.logout(token);
            } catch (RestClientException e) {
                // the session ends anyway, even if the server is unreachable
            }
        }
        session.invalidate();
        return REDIRECT_LOGIN;
    }
	
	@GetMapping("/dumpsters")
	public String getDumpsters(HttpSession session, Model model) {
		String token = getToken(session);
		if (token == null) {
			return REDIRECT_LOGIN;
		}
		List<DumpsterDTO> dumpsters = proxy.getAllDumpsters(token);
		model.addAttribute("dumpsters", dumpsters);
		return "dumpsters";
	}
	
//	@GetMapping("/dumpsters/new")
//	public String newDumpsterForm(HttpSession session, Model model) {
//		String token = getToken(session);
//		if (token == null) {
//			return REDIRECT_LOGIN;
//		}
//		model.addAttribute("dumpsterCreationDTO", new DumpsterCreationDTO());
//		return "new-dumpster";
//	}
	
	@PostMapping("/dumpsters/new")
	public String createDumpster(@ModelAttribute DumpsterCreationDTO dto, HttpSession session, RedirectAttributes redirect) {
		String token = getToken(session);
		if (token == null) {
			return REDIRECT_LOGIN;
		}
		DumpsterDTO dumpster = proxy.createDumpster(token, dto);
		if (dumpster == null) {
			redirect.addFlashAttribute("error", "Failed to create dumpster");
			return "redirect:/dumpsters/new";
		}
		return "redirect:/dumpsters";
	}
	
	@GetMapping("/dumpsters/usage")
	public String getDumpsterUsage(@RequestParam("dumpsterId") long dumpsterId,
			@RequestParam("start") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,
			@RequestParam("end") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end,
			HttpSession session, Model model) {
		String token = getToken(session);
		if (token == null) {
			return REDIRECT_LOGIN;
		}
		List<DumpsterUsageDTO> usage = proxy.getDumpsterUsage(token, dumpsterId, start, end);
		model.addAttribute("usage", usage);
		return "dumpster-usage";
	}
	
	@GetMapping("/dumpsters/status")
	public String getDumpstersStatus(@RequestParam("postalCode") String postalCode,
			@RequestParam("date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
			HttpSession session, Model model) {
		String token = getToken(session);
		if (token == null) {
			return REDIRECT_LOGIN;
		}
		FillLevel status = proxy.getDumpstersStatus(token, postalCode, date);
		model.addAttribute("status", status);
		return "dumpster-status";
	}
	
	@GetMapping("/plants")
	public String getRecyclingPlants(HttpSession session, Model model) {
		String token = getToken(session);
		if (token == null) {
			return REDIRECT_LOGIN;
		}
		List<RecyclingPlantDTO> plants = proxy.getRecyclingPlants(token);
		model.addAttribute("plants", plants);
		return "recycling-plants";
	}
	
	@PostMapping("/plants/assign")
	public String assignDumpsters(@RequestParam("plantId") long plantId,
			@RequestParam("dumpsterIds") List<Long> dumpsterIds,
			HttpSession session, RedirectAttributes redirect) {
		String token = getToken(session);
		if (token == null) {
			return REDIRECT_LOGIN;
		}
		boolean success = proxy.assignDumpsters(token, plantId, dumpsterIds);
		if (!success) {
			redirect.addFlashAttribute("error", "Failed to assign dumpsters");
		}
		return "redirect:/plants";
	}
	
	@GetMapping("/plants/capacity")
	public String getPlantCapacity(@RequestParam("plantId") long plantId,
			@RequestParam("date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
			HttpSession session, Model model) {
		String token = getToken(session);
		if (token == null) {
			return REDIRECT_LOGIN;
		}
		PlantCapacityDTO capacity = proxy.getPlantCapacity(token, plantId, date);
		model.addAttribute("capacity", capacity);
		return "plant-capacity";
	}
	
	

}

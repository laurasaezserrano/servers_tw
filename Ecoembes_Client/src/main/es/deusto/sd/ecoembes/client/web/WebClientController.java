package es.deusto.sd.ecoembes.client.web;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import es.deusto.sd.ecoembes.client.data.*;
import es.deusto.sd.ecoembes.client.proxies.IEcoembesServiceProxy;

@Controller
public class WebClientController {

    private final IEcoembesServiceProxy serviceProxy;
    private String token; // Estado de sesión del cliente

    public WebClientController(IEcoembesServiceProxy serviceProxy) {
        this.serviceProxy = serviceProxy;
    }

    @GetMapping("/")
    public String home() {
        return (token == null) ? "login" : "redirect:/dashboard";
    }

    @PostMapping("/login")
    public String login(@RequestParam String email, @RequestParam String password, RedirectAttributes redirectAttrs) {
        try {
            this.token = serviceProxy.login(email, password);
            return "redirect:/dashboard";
        } catch (Exception e) {
            redirectAttrs.addFlashAttribute("error", "Credenciales inválidas: " + e.getMessage());
            return "redirect:/";
        }
    }

    @PostMapping("/logout")
    public String logout() {
        if (token != null) {
            try {
                serviceProxy.logout(token);
            } finally {
                token = null;
            }
        }
        return "redirect:/";
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        if (token == null) return "redirect:/";
        model.addAttribute("dumpsters", serviceProxy.getAllDumpsters(token));
        model.addAttribute("plants", serviceProxy.getRecyclingPlants(token));
        return "dashboard";
    }

    @PostMapping("/dumpsters/create")
    public String createDumpster(@RequestParam int dumpID, @RequestParam String location,
                                 @RequestParam int capacity, RedirectAttributes redirectAttrs) {
        if (token == null) return "redirect:/";
        try {
            serviceProxy.createDumpster(dumpID, location, capacity, token);
            redirectAttrs.addFlashAttribute("success", "Contenedor creado correctamente.");
        } catch (Exception e) {
            redirectAttrs.addFlashAttribute("error", "Error al crear contenedor: " + e.getMessage());
        }
        return "redirect:/dashboard";
    }

    @GetMapping("/plants/capacity")
    public String checkCapacity(@RequestParam int plantId, @RequestParam String date, RedirectAttributes redirectAttrs) {
        if (token == null) return "redirect:/";
        try {
            float capacity = serviceProxy.getRecyclingPlantCapacity(plantId, date, token);
            redirectAttrs.addFlashAttribute("capacityResult", "Capacidad disponible para la planta " + plantId + " (" + date + "): " + capacity + " toneladas.");
        } catch (Exception e) {
            redirectAttrs.addFlashAttribute("error", "Error al consultar capacidad: " + e.getMessage());
        }
        return "redirect:/dashboard";
    }

    @PostMapping("/plants/assign")
    public String assignDumpsters(@RequestParam int plantId, @RequestParam List<Integer> dumpsterIds,
                                  RedirectAttributes redirectAttrs) {
        if (token == null) return "redirect:/";
        try {
            List<DumpsterDTO> all = serviceProxy.getAllDumpsters(token);
            List<DumpsterDTO> selected = all.stream()
                    .filter(d -> dumpsterIds.contains(d.getDumpID()))
                    .collect(Collectors.toList());

            serviceProxy.assignDumpstersToPlant(plantId, selected, token);
            redirectAttrs.addFlashAttribute("success", "Contenedores asignados y planta notificada.");
        } catch (Exception e) {
            redirectAttrs.addFlashAttribute("error", "Error en la asignación: " + e.getMessage());
        }
        return "redirect:/dashboard";
    }
}
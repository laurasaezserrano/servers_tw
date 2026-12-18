package es.deusto.sd.ecoembes.client;

import javax.swing.SwingUtilities;

import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

import es.deusto.sd.ecoembes.client.swing.SwingClientController;
import es.deusto.sd.ecoembes.client.swing.SwingClientGUI;

@SpringBootApplication
public class EcoembesClientApplication {

    public static void main(String[] args) {
        // headless(false) is required, otherwise Swing throws HeadlessException
        ConfigurableApplicationContext context = new SpringApplicationBuilder(EcoembesClientApplication.class)
        		.web(WebApplicationType.NONE)
                .headless(false)
                .run(args);

        SwingUtilities.invokeLater(() ->
                new SwingClientGUI(context.getBean(SwingClientController.class)).setVisible(true));
    }
}
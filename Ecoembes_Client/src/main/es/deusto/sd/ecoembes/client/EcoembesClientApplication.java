package es.deusto.sd.ecoembes.client.application;

@SpringBootApplication
public class EcoembesClientApplication {

    public static void main(String[] args) {
        // headless(false) is required, otherwise Swing throws HeadlessException
        ConfigurableApplicationContext context = new SpringApplicationBuilder(EcoembesClientApplication.class)
                .headless(false)
                .run(args);

        SwingUtilities.invokeLater(() ->
                new SwingClientGUI(context.getBean(SwingClientController.class)).setVisible(true));
    }
}
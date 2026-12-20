package pl.htl;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Punkt startowy aplikacji HTL.
 */
@SpringBootApplication
@EnableScheduling
@ConfigurationPropertiesScan
public class HtlApplication {

    /**
     * Uruchamia aplikację.
     *
     * @param args argumenty wiersza poleceń
     */
    public static void main(String[] args) {
        SpringApplication.run(HtlApplication.class, args);
    }
}

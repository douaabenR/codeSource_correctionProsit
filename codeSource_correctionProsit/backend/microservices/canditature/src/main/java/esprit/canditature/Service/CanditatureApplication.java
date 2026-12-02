package esprit.canditature.Service;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.boot.persistence.autoconfigure.EntityScan;

@SpringBootApplication(scanBasePackages = "esprit.canditature")
@EntityScan(basePackages = "esprit.canditature.entity")
@EnableJpaRepositories(basePackages = "esprit.canditature.repository")
@EnableDiscoveryClient
@EnableFeignClients(basePackages = "esprit.canditature.FeignClient")
public class CanditatureApplication {

	public static void main(String[] args) {
		SpringApplication.run(CanditatureApplication.class, args);
	}
}

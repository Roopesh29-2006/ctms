package com.example.college.cmts;

import com.college.ctms.entity.Bus;
import com.college.ctms.repository.BusRepository;
import com.example.college.cmts.entity.User;
import com.example.college.cmts.repository.UserRepository;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootApplication(scanBasePackages = {"com.example.college.cmts", "com.college.ctms"})
@EntityScan(basePackageClasses = {Bus.class, User.class})
@EnableJpaRepositories(basePackageClasses = {BusRepository.class, UserRepository.class})
public class CmtsApplication {

	public static void main(String[] args) {
		SpringApplication.run(CmtsApplication.class, args);

		System.out.println("Hello World");
	}

}
